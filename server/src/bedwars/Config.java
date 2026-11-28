package bedwars;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

record Config(String host, int port, String basePath, String apiKey,
              Duration boardTtl, Duration playerTtl, boolean guildTags, boolean mock,
              int top, String poolFile, int poolMax, String apiUrl, String mojangUrl) {

    private static final String TEMPLATE = """
        # Bedwars Leaderboards configuration. Restart the server after editing.

        # Address and port to listen on. Use 127.0.0.1 if a reverse proxy sits in front.
        host=0.0.0.0
        port=8080

        # Hypixel API key from https://developer.hypixel.net
        hypixel.api-key=

        # Only needed if your reverse proxy does not strip the URL prefix, e.g. /bedwars
        base-path=

        # Minutes to cache the leaderboard, and each player's stats
        cache.minutes=5
        player.cache.minutes=30

        # How many players the leaderboard shows
        top=100

        # Hypixel only publishes about 10 players per board, so the leaderboard is built from
        # those boards plus every player someone searches for who is good enough to make the top.
        # Those extra players are remembered in this file so the board fills out over time.
        # Leave blank to forget them on restart.
        pool.file=pool.txt
        pool.max=300

        # Look up each player's guild tag (one extra API request per player)
        guild.tags=true

        # Serve generated data instead of calling Hypixel, handy for trying the UI
        mock=false
        """;

    static Config load(String[] args) throws IOException {
        Path file = Path.of("config.properties");
        String keyArg = null;
        String portArg = null;
        for (int i = 0; i + 1 < args.length; i++) {
            switch (args[i]) {
                case "--config" -> file = Path.of(args[i + 1]);
                case "--key" -> keyArg = args[i + 1];
                case "--port" -> portArg = args[i + 1];
                default -> { }
            }
        }

        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) { p.load(in); }
        } else {
            Files.writeString(file, TEMPLATE);
            System.out.println("Wrote a default config to " + file.toAbsolutePath());
        }

        // precedence: command line > environment > config file
        String key = first(keyArg, System.getenv("HYPIXEL_API_KEY"), p.getProperty("hypixel.api-key"));
        if (key.isBlank() && Files.exists(Path.of("hypixel-key.txt"))) key = Files.readString(Path.of("hypixel-key.txt"));
        int port = Integer.parseInt(first(portArg, System.getenv("PORT"), p.getProperty("port"), "8080"));

        String base = p.getProperty("base-path", "").trim();
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (!base.isEmpty() && !base.startsWith("/")) base = "/" + base;

        return new Config(
            p.getProperty("host", "0.0.0.0").trim(), port, base, key.trim(),
            minutes(p, "cache.minutes", 5), minutes(p, "player.cache.minutes", 30),
            !"false".equalsIgnoreCase(p.getProperty("guild.tags", "true").trim()),
            "true".equalsIgnoreCase(p.getProperty("mock", "false").trim()) || "1".equals(System.getenv("HYPIXEL_MOCK")),
            Math.max(1, Integer.parseInt(p.getProperty("top", "100").trim())),
            p.getProperty("pool.file", "pool.txt").trim(),
            Math.max(0, Integer.parseInt(p.getProperty("pool.max", "300").trim())),
            slash(first(System.getenv("HYPIXEL_API_URL"), p.getProperty("hypixel.api-url"), "https://api.hypixel.net/v2")),
            slash(first(System.getenv("MOJANG_API_URL"), p.getProperty("mojang.api-url"), "https://api.mojang.com")));
    }

    private static Duration minutes(Properties p, String name, int fallback) {
        return Duration.ofMinutes(Long.parseLong(p.getProperty(name, String.valueOf(fallback)).trim()));
    }

    private static String slash(String url) { return url.endsWith("/") ? url : url + "/"; }

    private static String first(String... values) {
        for (String v : values) if (v != null && !v.isBlank()) return v.trim();
        return "";
    }
}
