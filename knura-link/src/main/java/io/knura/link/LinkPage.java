package io.knura.link;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.knura.core.admin.AdminTokens;
import io.knura.core.admin.LocalAddresses;
import io.knura.core.admin.PrivateFiles;
import io.knura.core.resolver.FlatJson;
import io.knura.knurgn.Delivery;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.System.Logger.Level;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * knura-link's own setup page, at {@code http://127.0.0.1:8428/}: pairing, connectors, and how
 * the home link is doing. It only listens on this computer. Opening it needs the sign-in link
 * that {@code knura-link open} opens (or that knura-link prints when it starts): a fresh random
 * key each start, also saved in {@code link-page.properties}, a file only this user can read. So
 * other people and programs on this computer can't change the home link through the page.
 *
 * <p>Like knurd's page, it also refuses requests whose Host isn't this computer (a web page
 * pointing its own domain here) and changes that lack {@code X-Knura-Request: 1} or come from
 * another site. The page's files are inside knura-link's jar; nothing is loaded from the internet.
 */
final class LinkPage implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger("knura-link");
    static final int DEFAULT_PORT = 8428;
    static final String LINK_FILE = "link-page.properties";
    static final String COOKIE = "knura_link_session";
    static final String REQUEST_HEADER = "X-Knura-Request";
    static final Duration IDLE = Duration.ofHours(12);
    private static final int MAX_BODY = 16_384;
    private static final String ROOT = "/io/knura/link/page/";
    private static final String SHARED = "/io/knura/core/";
    private static final Map<String, String> FILES = Map.of(
            "/", "index.html",
            "/app.css", "app.css",
            "/app.js", "app.js",
            "/fonts/fonts.css", "fonts/fonts.css",
            "/fonts/inter-latin-400-normal.woff2", "fonts/inter-latin-400-normal.woff2",
            "/fonts/inter-latin-500-normal.woff2", "fonts/inter-latin-500-normal.woff2",
            "/fonts/inter-latin-600-normal.woff2", "fonts/inter-latin-600-normal.woff2",
            "/fonts/jetbrains-mono-latin-400-normal.woff2", "fonts/jetbrains-mono-latin-400-normal.woff2",
            "/fonts/jetbrains-mono-latin-500-normal.woff2", "fonts/jetbrains-mono-latin-500-normal.woff2");
    static final String CSP = "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self';"
            + " img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";
    private static final Pattern CONNECTOR_PATH = Pattern.compile("/api/connectors/([A-Za-z0-9._-]{1,64})(/test)?");
    /** Where Home Assistant usually answers, for "Find it". */
    static final List<String> HOME_ASSISTANT_GUESSES = List.of(
            "http://homeassistant.local:8123", "http://homeassistant:8123", "http://127.0.0.1:8123");

    private final LinkHome home;
    private final LinkRunner runner;
    private final Activity activity;
    private final Clock clock;
    private final String version;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> sessions = new HashMap<>();
    private final HttpServer server;
    private final String key;
    private final Path linkFile;
    private volatile List<String> homeAssistantGuesses = HOME_ASSISTANT_GUESSES;

    /** Starts the page on 127.0.0.1:{@code port} (0 picks a free one) and saves the sign-in link. */
    LinkPage(LinkHome home, LinkRunner runner, Activity activity, Clock clock, String version, int port) throws IOException {
        this.home = home;
        this.runner = runner;
        this.activity = activity;
        this.clock = clock;
        this.version = version;
        byte[] b = new byte[32];
        random.nextBytes(b);
        this.key = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 16);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::handle);
        server.start();
        this.linkFile = home.folder().resolve(LINK_FILE);
        PrivateFiles.replace(linkFile, "# The setup page's sign-in link while knura-link runs. Keep it private.\nurl="
                + signInLink() + "\n");
    }

    int port() {
        return server.getAddress().getPort();
    }

    /** The address that signs this browser in, then shows the page. */
    String signInLink() {
        return "http://127.0.0.1:" + port() + "/signin?key=" + key;
    }

    /** Tests point "Find it" at their own server. */
    void guessHomeAssistantAt(List<String> guesses) {
        this.homeAssistantGuesses = guesses;
    }

    /** The sign-in link saved by a running knura-link, from {@code link-page.properties}. */
    static Optional<String> savedLink(Path folder) throws IOException {
        Path file = folder.resolve(LINK_FILE);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.startsWith("url=")) {
                return Optional.of(line.substring(4).trim());
            }
        }
        return Optional.empty();
    }

    private boolean closed;

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        server.stop(0);
        try {
            Files.deleteIfExists(linkFile);
        } catch (IOException e) {
            // it's only a sign-in link to a page that no longer answers
        }
    }

    // ---- requests ----

    private record Answer(int status, String json, String location, String cookie) {
        static Answer ok(String json) {
            return new Answer(200, json, null, null);
        }

        static Answer error(int status, String message) {
            return new Answer(status, "{\"error\":" + Json.quote(message) + "}", null, null);
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getRawPath();
            Headers headers = exchange.getRequestHeaders();
            if (!loopbackHost(headers.getFirst("Host"))) {
                // A web page can point its own domain at this computer (DNS rebinding); refuse it.
                send(exchange, Answer.error(403, "open this page at http://127.0.0.1:" + port() + "/"));
                return;
            }
            if (("GET".equals(method) || "HEAD".equals(method)) && FILES.containsKey(path)) {
                sendFile(exchange, FILES.get(path));
                return;
            }
            if ("GET".equals(method) && path.equals("/signin")) {
                send(exchange, signIn(exchange.getRequestURI().getRawQuery()));
                return;
            }
            if (!path.startsWith("/api/")) {
                send(exchange, Answer.error(404, "not found"));
                return;
            }
            if (!"1".equals(headers.getFirst(REQUEST_HEADER))) {
                send(exchange, Answer.error(403, "browser requests need the " + REQUEST_HEADER + ": 1 header"));
                return;
            }
            String origin = headers.getFirst("Origin");
            if (origin != null && !sameOrigin(origin, headers.getFirst("Host"))) {
                send(exchange, Answer.error(403, "this request came from another web site"));
                return;
            }
            if (!signedIn(fromCookie(headers.getFirst("Cookie")))) {
                send(exchange, Answer.error(401, "open this page with: knura-link open"));
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
            if (body.length > MAX_BODY) {
                send(exchange, Answer.error(413, "that's too long"));
                return;
            }
            Answer answer;
            try {
                answer = route(method, path, body);
            } catch (LinkHome.NotFound e) {
                answer = Answer.error(404, e.getMessage());
            } catch (IllegalArgumentException e) {
                answer = Answer.error(400, e.getMessage());
            } catch (IOException | RuntimeException e) {
                LOG.log(Level.ERROR, "setup page request " + method + " " + path + " failed", e);
                answer = Answer.error(500, "something went wrong; the log has the details");
            }
            send(exchange, answer);
        }
    }

    private Answer route(String method, String path, byte[] body) throws IOException {
        Map<String, Object> f = body.length == 0 ? Map.of() : fields(body);
        Matcher connector = CONNECTOR_PATH.matcher(path);
        switch (path) {
            case "/api/status" -> {
                return "GET".equals(method) ? Answer.ok(status()) : notAllowed();
            }
            case "/api/logs" -> {
                return "GET".equals(method) ? Answer.ok("{\"lines\":" + list(activity.lines()) + "}") : notAllowed();
            }
            case "/api/pair" -> {
                if (!"POST".equals(method)) {
                    return notAllowed();
                }
                LinkConfig config = home.pair(text(f, "code"));
                LOG.log(Level.INFO, "paired with {0} (account {1})", config.url().getHost(), config.owner());
                runner.start(config, home.offered());
                return Answer.ok(status());
            }
            case "/api/unpair" -> {
                if (!"POST".equals(method)) {
                    return notAllowed();
                }
                runner.stop();
                home.unpair();
                LOG.log(Level.INFO, "unpaired from the setup page");
                return Answer.ok(status());
            }
            case "/api/reconnect" -> {
                if (!"POST".equals(method)) {
                    return notAllowed();
                }
                if (home.paired()) {
                    runner.start(home.config(), home.offered());
                }
                return Answer.ok(status());
            }
            case "/api/connectors" -> {
                if (!"POST".equals(method)) {
                    return notAllowed();
                }
                String type = text(f, "type");
                String id = text(f, "id");
                Optional<String> secret = home.putConnection(type, id, text(f, "url"), text(f, "secret"));
                LOG.log(Level.INFO, "the setup page saved connector {0}", id);
                runner.offer(home.offered());
                return Answer.ok("{\"id\":" + Json.quote(id) + ",\"secret\":" + Json.quote(secret.orElse(null)) + "}");
            }
            case "/api/find-home-assistant" -> {
                return "POST".equals(method) ? Answer.ok("{\"url\":" + Json.quote(findHomeAssistant().orElse(null)) + "}")
                        : notAllowed();
            }
            default -> {
                if (!connector.matches()) {
                    return Answer.error(404, "not found");
                }
                String id = connector.group(1);
                if (connector.group(2) != null) {
                    if (!"POST".equals(method)) {
                        return notAllowed();
                    }
                    Delivery d = home.test(id);
                    return Answer.ok("{\"id\":" + Json.quote(id) + ",\"result\":"
                            + Json.quote(d.status().name().toLowerCase(Locale.ROOT)) + ",\"detail\":" + Json.quote(d.detail()) + "}");
                }
                if (!"DELETE".equals(method)) {
                    return notAllowed();
                }
                home.removeConnection(id);
                LOG.log(Level.INFO, "the setup page removed connector {0}", id);
                runner.offer(home.offered());
                return Answer.ok("{\"removed\":" + Json.quote(id) + "}");
            }
        }
    }

    private static Answer notAllowed() {
        return Answer.error(405, "not allowed");
    }

    /** Everything the page shows, in one answer. Never holds a token or secret. */
    String status() throws IOException {
        StringBuilder json = new StringBuilder("{\"version\":").append(Json.quote(version))
                .append(",\"folder\":").append(Json.quote(shortFolder(home.folder())))
                .append(",\"page\":").append(Json.quote("http://127.0.0.1:" + port() + "/"))
                .append(",\"started\":\"").append(activity.started()).append('"');
        boolean paired = home.paired();
        json.append(",\"paired\":").append(paired);
        if (paired) {
            try {
                LinkConfig config = home.config();
                json.append(",\"server\":").append(Json.quote(config.url().getHost()))
                        .append(",\"owner\":").append(Json.quote(config.owner()));
            } catch (IllegalArgumentException e) {
                json.append(",\"problem\":").append(Json.quote(e.getMessage()));
            }
        }
        LinkRunner.Status s = runner.status();
        json.append(",\"state\":").append(Json.quote(s.state().name().toLowerCase(Locale.ROOT)))
                .append(",\"since\":\"").append(s.since()).append('"')
                .append(",\"why\":").append(Json.quote(s.why()))
                .append(",\"offered\":").append(list(List.copyOf(runner.offered())))
                .append(",\"tapCount\":").append(activity.tapCount())
                .append(",\"failedCount\":").append(activity.failedCount())
                .append(",\"connectors\":[");
        Map<String, Activity.Result> last = activity.last();
        String sep = "";
        for (LinkHome.Connection c : home.connections()) {
            json.append(sep).append("{\"type\":").append(Json.quote(c.type())).append(",\"id\":").append(Json.quote(c.id()))
                    .append(",\"url\":").append(Json.quote(c.url())).append(",\"usedBy\":").append(list(c.usedBy()))
                    .append(",\"last\":").append(result(last.get(c.id()))).append('}');
            sep = ",";
        }
        json.append("],\"taps\":[");
        sep = "";
        for (Activity.Tap t : activity.taps()) {
            json.append(sep).append("{\"time\":\"").append(t.time()).append("\",\"uid\":").append(Json.quote(t.uid()))
                    .append(",\"name\":").append(Json.quote(t.name())).append(",\"results\":{");
            String sep2 = "";
            for (Map.Entry<String, Activity.Result> e : t.results().entrySet()) {
                json.append(sep2).append(Json.quote(e.getKey())).append(':').append(result(e.getValue()));
                sep2 = ",";
            }
            json.append("}}");
            sep = ",";
        }
        return json.append("]}").toString();
    }

    /** The settings folder, with the home folder written as ~ the way people type it. */
    static String shortFolder(Path folder) {
        Path userHome = Path.of(System.getProperty("user.home", "/nonexistent")).toAbsolutePath();
        Path f = folder.toAbsolutePath();
        return f.startsWith(userHome) && !f.equals(userHome)
                ? "~" + java.io.File.separator + userHome.relativize(f) : f.toString();
    }

    private static String result(Activity.Result r) {
        if (r == null) {
            return "null";
        }
        return "{\"time\":\"" + r.time() + "\",\"outcome\":" + Json.quote(r.outcome()) + ",\"detail\":" + Json.quote(r.detail())
                + ",\"test\":" + r.test() + "}";
    }

    private static String list(List<String> items) {
        StringBuilder out = new StringBuilder("[");
        String sep = "";
        for (String s : items) {
            out.append(sep).append(Json.quote(s));
            sep = ",";
        }
        return out.append(']').toString();
    }

    /** Asks the usual addresses whether Home Assistant is there; the first that answers wins. */
    Optional<String> findHomeAssistant() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .proxy(java.net.ProxySelector.of(null)).followRedirects(HttpClient.Redirect.NEVER).build();
        List<CompletableFuture<String>> asks = homeAssistantGuesses.stream().map(base -> http.sendAsync(
                HttpRequest.newBuilder(URI.create(base + "/manifest.json")).timeout(Duration.ofSeconds(3)).GET().build(),
                HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> r.statusCode() == 200 && r.body().contains("Home Assistant") ? base : null)
                .exceptionally(e -> null)).toList();
        for (CompletableFuture<String> ask : asks) {
            String found = ask.join();
            if (found != null) {
                return Optional.of(found);
            }
        }
        return Optional.empty();
    }

    // ---- signing in ----

    private Answer signIn(String query) {
        String given = null;
        if (query != null) {
            for (String part : query.split("&")) {
                if (part.startsWith("key=")) {
                    given = part.substring(4);
                }
            }
        }
        if (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8))) {
            return new Answer(403, "{\"error\":\"that sign-in link is old; run knura-link open for a new one\"}", null, null);
        }
        byte[] b = new byte[32];
        random.nextBytes(b);
        String session = "knlps_" + Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        synchronized (sessions) {
            expire();
            sessions.put(AdminTokens.hash(session), clock.instant());
        }
        return new Answer(303, null, "/", COOKIE + "=" + session + "; Path=/; Max-Age=" + IDLE.toSeconds()
                + "; HttpOnly; SameSite=Strict");
    }

    private boolean signedIn(String session) {
        if (session == null) {
            return false;
        }
        String hash = AdminTokens.hash(session);
        synchronized (sessions) {
            expire();
            if (!sessions.containsKey(hash)) {
                return false;
            }
            sessions.put(hash, clock.instant());
            return true;
        }
    }

    private void expire() {
        Instant now = clock.instant();
        sessions.values().removeIf(used -> !now.isBefore(used.plus(IDLE)));
        while (sessions.size() > 50) {
            sessions.remove(sessions.entrySet().stream().min(Map.Entry.comparingByValue()).orElseThrow().getKey());
        }
    }

    static String fromCookie(String header) {
        if (header == null) {
            return null;
        }
        for (String part : header.split(";")) {
            String p = part.trim();
            if (p.startsWith(COOKIE + "=")) {
                return p.substring(COOKIE.length() + 1);
            }
        }
        return null;
    }

    /** Whether a Host header (with or without a port) names this computer. */
    static boolean loopbackHost(String host) {
        if (host == null) {
            return false;
        }
        String h = host.trim();
        if (h.startsWith("[")) {
            int end = h.indexOf(']');
            h = end < 0 ? h : h.substring(0, end + 1);
        } else if (h.indexOf(':') >= 0 && h.indexOf(':') == h.lastIndexOf(':')) {
            h = h.substring(0, h.indexOf(':'));
        }
        return LocalAddresses.isLoopbackName(h);
    }

    static boolean sameOrigin(String origin, String host) {
        if (host == null) {
            return false;
        }
        try {
            URI o = new URI(origin);
            return "http".equals(o.getScheme()) && o.getRawAuthority() != null && o.getRawAuthority().equalsIgnoreCase(host.trim());
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static Map<String, Object> fields(byte[] body) {
        try {
            return FlatJson.parse(new String(body, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("the request isn't JSON");
        }
    }

    private static String text(Map<String, Object> f, String name) {
        return f.get(name) instanceof String s ? s : null;
    }

    // ---- answers ----

    private static void send(HttpExchange exchange, Answer answer) throws IOException {
        Headers h = exchange.getResponseHeaders();
        security(h);
        h.set("Cache-Control", "no-store");
        if (answer.cookie() != null) {
            h.add("Set-Cookie", answer.cookie());
        }
        if (answer.location() != null) {
            h.set("Location", answer.location());
            exchange.sendResponseHeaders(answer.status(), -1);
            return;
        }
        byte[] body = answer.json().getBytes(StandardCharsets.UTF_8);
        h.set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(answer.status(), body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static void sendFile(HttpExchange exchange, String name) throws IOException {
        String root = name.startsWith("fonts/") ? SHARED : ROOT;
        byte[] body;
        try (InputStream in = LinkPage.class.getResourceAsStream(root + name)) {
            if (in == null) {
                send(exchange, Answer.error(404, "not found"));
                return;
            }
            body = in.readAllBytes();
        }
        Headers h = exchange.getResponseHeaders();
        security(h);
        h.set("Content-Type", type(name));
        h.set("Cache-Control", "no-cache");
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static void security(Headers h) {
        h.set("X-Content-Type-Options", "nosniff");
        h.set("X-Frame-Options", "DENY");
        h.set("Referrer-Policy", "no-referrer");
        h.set("Content-Security-Policy", CSP);
    }

    private static String type(String name) {
        if (name.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".woff2")) {
            return "font/woff2";
        }
        return "text/javascript; charset=utf-8";
    }
}
