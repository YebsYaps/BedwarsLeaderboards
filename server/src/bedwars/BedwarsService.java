package bedwars;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

/**
 * Builds the leaderboard and caches the result.
 *
 * Hypixel only lists about ten players per board, so the tracked set is every player on a
 * Bedwars board plus the {@link Pool} of players who were searched for and were good enough
 * to belong in the top. The page ranks that set and shows the top N.
 */
final class BedwarsService {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private record Cached<T>(T value, long fetchedAt) {
        boolean fresh(long ttlMillis) { return System.currentTimeMillis() - fetchedAt < ttlMillis; }
    }

    private final Config config;
    private final HypixelClient api;
    private final Pool pool;
    private final Map<String, Cached<PlayerRow>> players = new ConcurrentHashMap<>();
    // A lock rather than `synchronized`: the build waits on virtual threads, and blocking inside a
    // synchronized block pins the carrier thread, which can deadlock the whole server on few cores.
    private final ReentrantLock buildLock = new ReentrantLock();
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private volatile Cached<String> board;
    private volatile List<Double> levels = List.of(); // overall level of everyone on the last board, highest first
    private volatile boolean dirty;
    private volatile String lastError; // why the most recent background build failed, if it did

    BedwarsService(Config config, HypixelClient api, Pool pool) {
        this.config = config;
        this.api = api;
        this.pool = pool;
    }

    /**
     * The leaderboard as JSON. Once there is a copy it is always served straight away; an old one
     * is refreshed in the background, so nobody waits on Hypixel (and a Hypixel outage just means
     * slightly old data).
     */
    String leaderboardJson() throws IOException, InterruptedException {
        Cached<String> cached = board;
        if (cached != null) {
            if (dirty || !cached.fresh(config.boardTtl().toMillis())) refreshInBackground();
            return cached.value();
        }

        // First load: build in the background and wait a little. Building means fetching every player's
        // stats, which can outlast a reverse proxy's timeout (a 504), so past ~15 s the page is told to
        // check back instead of keeping the connection open.
        String failed = lastError;
        if (failed != null && !refreshing.get()) { // report the failure once; the next request tries again
            lastError = null;
            throw new IOException(failed);
        }
        refreshInBackground();
        long deadline = System.currentTimeMillis() + 15_000;
        while (board == null && lastError == null && System.currentTimeMillis() < deadline) Thread.sleep(250);
        if (board != null) return board.value();
        if (lastError != null) throw new IOException(lastError);
        return "{\"success\":true,\"loading\":true}";
    }

    private String rebuild() throws IOException, InterruptedException {
        buildLock.lockInterruptibly();
        try {
            Cached<String> cached = board;
            if (cached != null && !dirty && cached.fresh(config.boardTtl().toMillis())) return cached.value();
            dirty = false;
            try {
                String json = buildBoard();
                board = new Cached<>(json, System.currentTimeMillis());
                return json;
            } catch (IOException e) {
                if (cached != null) return cached.value();
                throw e;
            }
        } finally {
            buildLock.unlock();
        }
    }

    private void refreshInBackground() {
        if (!refreshing.compareAndSet(false, true)) return;
        Thread.startVirtualThread(() -> {
            try {
                rebuild();
            } catch (IOException e) {
                lastError = e.getMessage(); // an old copy, if any, keeps being served
                System.out.println("Could not build the leaderboard: " + e.getMessage());
            } catch (RuntimeException e) {
                e.printStackTrace();
                lastError = "Server error: " + e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                refreshing.set(false);
            }
        });
    }

    static boolean validUsername(String name) { return USERNAME.matcher(name).matches(); }

    Optional<PlayerRow> lookup(String name) throws IOException, InterruptedException {
        if (config.mock()) return Optional.of(MockData.player(name, Math.abs(name.hashCode()) % 500 + 100));
        Optional<String> uuid = api.uuidForName(name);
        if (uuid.isEmpty()) return Optional.empty();
        Optional<PlayerRow> row = row(uuid.get());
        row.ifPresent(this::rememberIfTop);
        return row;
    }

    /** Players who would make the top get tracked from now on, so the board fills out as people search. */
    private void rememberIfTop(PlayerRow row) {
        List<Double> sorted = levels;
        boolean qualifies = sorted.size() < config.top() || row.level() >= sorted.get(config.top() - 1);
        if (qualifies && !pool.ids().contains(row.uuid())) {
            pool.add(row.uuid());
            dirty = true;
        }
    }

    private String buildBoard() throws IOException, InterruptedException {
        List<String> titles = new ArrayList<>();
        List<PlayerRow> rows = new ArrayList<>();

        if (config.mock()) {
            titles.addAll(MockData.boards());
            rows.addAll(MockData.players());
        } else {
            Map<String, List<String>> leaderOf = new LinkedHashMap<>(); // uuid -> boards they lead
            for (Object entry : Json.list(api.leaderboards().get("BEDWARS"))) {
                Map<String, Object> b = Json.object(entry);
                String prefix = Json.string(b, "prefix", "");
                String title = Json.string(b, "title", "?");
                String name = prefix.isBlank() ? title : prefix + " " + title;
                titles.add(name);
                for (Object uuid : Json.list(b.get("leaders"))) {
                    leaderOf.computeIfAbsent(String.valueOf(uuid).replace("-", "").toLowerCase(), k -> new ArrayList<>()).add(name);
                }
            }
            Set<String> tracked = new LinkedHashSet<>(leaderOf.keySet());
            tracked.addAll(pool.ids());

            Map<String, Future<Optional<PlayerRow>>> pending = new LinkedHashMap<>();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                tracked.forEach(uuid -> pending.put(uuid, executor.submit(() -> row(uuid))));
                for (var e : pending.entrySet()) {
                    try {
                        e.getValue().get().ifPresent(r -> rows.add(r.withTops(leaderOf.getOrDefault(e.getKey(), List.of()))));
                    } catch (Exception ignored) {
                        // a single failed player shouldn't sink the whole board
                    }
                }
            }
            if (rows.isEmpty()) throw new IOException("Hypixel returned no player data. Check your API key and rate limit.");
        }

        levels = rows.stream().map(PlayerRow::level).sorted(Comparator.reverseOrder()).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("updated", System.currentTimeMillis());
        out.put("top", config.top());
        out.put("boards", titles);
        out.put("players", rows.stream().map(PlayerRow::toJson).toList());
        return Json.write(out);
    }

    private Optional<PlayerRow> row(String uuid) throws IOException, InterruptedException {
        String id = uuid.replace("-", "").toLowerCase();
        Cached<PlayerRow> cached = players.get(id);
        if (cached != null && cached.fresh(config.playerTtl().toMillis())) return Optional.of(cached.value());
        try {
            Optional<Map<String, Object>> raw = api.player(id);
            if (raw.isEmpty()) return Optional.empty();
            PlayerRow row = BedwarsStats.parse(id, raw.get());
            if (config.guildTags()) row = withGuild(row);
            players.put(id, new Cached<>(row, System.currentTimeMillis()));
            return Optional.of(row);
        } catch (IOException e) {
            if (cached != null) return Optional.of(cached.value());
            throw e;
        }
    }

    private PlayerRow withGuild(PlayerRow row) {
        try {
            Optional<Map<String, Object>> guild = api.guild(row.uuid());
            if (guild.isPresent() && guild.get().get("tag") instanceof String tag) {
                return row.withGuild(tag, Rank.colour(Json.string(guild.get(), "tagColor", "GRAY")));
            }
        } catch (IOException e) {
            // the tag is cosmetic, so rate limits here are not worth failing over
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return row;
    }
}
