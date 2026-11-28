package bedwars;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Thin wrapper over the Hypixel and Mojang HTTP APIs. */
final class HypixelClient {
    private static final Pattern MOJANG_ID = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final int MAX_RETRIES = 4;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final Semaphore inFlight = new Semaphore(6); // keeps bursts well under the key's rate limit
    private final String apiKey;
    private final String api;
    private final String mojang;

    HypixelClient(String apiKey, String api, String mojang) {
        this.apiKey = apiKey;
        this.api = api;
        this.mojang = mojang;
    }

    private Map<String, Object> get(String path) throws IOException, InterruptedException {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(api + path)).timeout(Duration.ofSeconds(15));
        if (!apiKey.isBlank()) req.header("API-Key", apiKey);
        HttpRequest request = req.build();

        for (int attempt = 0; ; attempt++) {
            HttpResponse<String> res;
            inFlight.acquire();
            try {
                res = http.send(request, HttpResponse.BodyHandlers.ofString());
            } finally {
                inFlight.release();
            }

            // Rate limited: wait as long as Hypixel asks, then try again.
            if (res.statusCode() == 429 && attempt < MAX_RETRIES) {
                long wait = res.headers().firstValue("Retry-After").map(HypixelClient::seconds).orElse(2L << attempt);
                Thread.sleep(Math.min(Math.max(wait, 1), 60) * 1000);
                continue;
            }

            Map<String, Object> body;
            try {
                body = Json.object(Json.parse(res.body()));
            } catch (RuntimeException e) {
                throw new IOException("Hypixel sent a response that could not be read (HTTP " + res.statusCode() + ")");
            }
            if (!Boolean.TRUE.equals(body.get("success"))) {
                throw new IOException(Json.string(body, "cause", "Hypixel API error (HTTP " + res.statusCode() + ")"));
            }
            return body;
        }
    }

    private static long seconds(String header) {
        try { return Long.parseLong(header.trim()); } catch (NumberFormatException e) { return 5; }
    }

    Map<String, Object> leaderboards() throws IOException, InterruptedException {
        return Json.object(get("leaderboards").get("leaderboards"));
    }

    /** The raw player object, or empty if the account has never joined Hypixel. */
    Optional<Map<String, Object>> player(String uuid) throws IOException, InterruptedException {
        Map<String, Object> player = Json.object(get("player?uuid=" + uuid).get("player"));
        return player.isEmpty() ? Optional.empty() : Optional.of(player);
    }

    /** The player's guild object, or empty if they are not in one. */
    Optional<Map<String, Object>> guild(String uuid) throws IOException, InterruptedException {
        Map<String, Object> guild = Json.object(get("guild?player=" + uuid).get("guild"));
        return guild.isEmpty() ? Optional.empty() : Optional.of(guild);
    }

    Optional<String> uuidForName(String name) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(mojang + "users/profiles/minecraft/" + name))
            .timeout(Duration.ofSeconds(10)).build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        Matcher m = MOJANG_ID.matcher(res.body());
        return res.statusCode() == 200 && m.find() ? Optional.of(m.group(1).toLowerCase()) : Optional.empty();
    }
}
