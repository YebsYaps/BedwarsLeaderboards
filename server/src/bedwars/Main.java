package bedwars;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

public final class Main {
    private static final Map<String, String> MIME = Map.of(
        "html", "text/html; charset=utf-8", "js", "text/javascript; charset=utf-8",
        "css", "text/css; charset=utf-8", "svg", "image/svg+xml", "png", "image/png",
        "ico", "image/x-icon", "json", "application/json", "woff2", "font/woff2", "woff", "font/woff");

    private final Config config;
    private final BedwarsService service;

    private Main(Config config) {
        this.config = config;
        this.service = new BedwarsService(config,
            new HypixelClient(config.apiKey(), config.apiUrl(), config.mojangUrl()),
            new Pool(config.poolFile(), config.poolMax()));
    }

    public static void main(String[] args) throws IOException {
        Config config = Config.load(args);
        if (config.apiKey().isBlank() && !config.mock()) {
            System.out.println("Warning: no Hypixel API key set (hypixel.api-key in config.properties).");
        }
        new Main(config).start();
    }

    private void start() throws IOException {
        String base = config.basePath();
        HttpServer server = HttpServer.create(new InetSocketAddress(config.host(), config.port()), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext(base + "/api/bedwars", this::leaderboard);
        server.createContext(base + "/api/bedwars/lookup", this::lookup);
        server.createContext(base.isEmpty() ? "/" : base + "/", this::staticFile);
        if (!base.isEmpty()) {
            // relative API paths only work with the trailing slash
            server.createContext(base, ex -> {
                ex.getResponseHeaders().set("Location", base + "/");
                ex.sendResponseHeaders(301, -1);
                ex.close();
            });
        }
        server.start();
        System.out.println("Listening on http://" + config.host() + ":" + config.port() + base + "/");
    }

    private void leaderboard(HttpExchange ex) throws IOException {
        try {
            sendJson(ex, service.leaderboardJson());
        } catch (IOException e) {
            sendJson(ex, failure(e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJson(ex, failure("Interrupted"));
        } catch (RuntimeException e) {
            e.printStackTrace();
            sendJson(ex, failure("Server error: " + e));
        }
    }

    private void lookup(HttpExchange ex) throws IOException {
        String name = queryParam(ex, "name");
        if (!BedwarsService.validUsername(name)) {
            sendJson(ex, failure("Invalid username"));
            return;
        }
        try {
            Optional<PlayerRow> row = service.lookup(name);
            sendJson(ex, row.isPresent()
                ? Json.write(Map.of("success", true, "player", row.get().toJson()))
                : failure("Player not found"));
        } catch (IOException e) {
            sendJson(ex, failure(e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendJson(ex, failure("Interrupted"));
        }
    }

    private void staticFile(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.startsWith(config.basePath())) path = path.substring(config.basePath().length());
        if (path.isEmpty() || path.equals("/") || path.contains("..")) path = "/index.html";
        if (path.contains("/api/")) { // never answer an API call with the web page
            sendJson(ex, failure("No API at " + ex.getRequestURI().getPath() + ". If the site is served under a prefix like /bedwars "
                + "and your proxy does not strip it, set base-path=/bedwars in config.properties."));
            return;
        }

        byte[] data = resource("/static" + path);
        if (data == null) { // unknown path: hand back the app shell
            path = "/index.html";
            data = resource("/static/index.html");
        }
        if (data == null) {
            send(ex, 404, "text/plain", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (path.startsWith("/assets/")) ex.getResponseHeaders().set("Cache-Control", "public, max-age=31536000, immutable");
        String ext = path.substring(path.lastIndexOf('.') + 1);
        send(ex, 200, MIME.getOrDefault(ext, "application/octet-stream"), data);
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = Main.class.getResourceAsStream(name)) {
            return in == null ? null : in.readAllBytes();
        }
    }

    private static String failure(String cause) {
        return Json.write(Map.of("success", false, "cause", String.valueOf(cause)));
    }

    private static String queryParam(HttpExchange ex, String key) {
        String query = ex.getRequestURI().getRawQuery();
        if (query == null) return "";
        for (String pair : query.split("&")) {
            if (pair.startsWith(key + "=")) return URLDecoder.decode(pair.substring(key.length() + 1), StandardCharsets.UTF_8).trim();
        }
        return "";
    }

    private static void sendJson(HttpExchange ex, String json) throws IOException {
        send(ex, 200, "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(body); }
    }
}
