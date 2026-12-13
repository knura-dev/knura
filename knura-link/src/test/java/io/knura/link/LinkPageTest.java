package io.knura.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The setup page on a free port, with a real settings folder and a fake Home Assistant. */
class LinkPageTest {
    @TempDir
    Path dir;

    private final HttpClient http = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build();
    private LiveEngine engine;
    private LinkRunner runner;
    private LinkPage page;
    private LinkHome home;
    private HttpServer fakeHomeAssistant;
    private final AtomicReference<String> hookPath = new AtomicReference<>();
    private String cookie;

    @BeforeEach
    void start() throws IOException {
        Clock clock = Clock.systemUTC();
        Activity activity = new Activity(clock);
        engine = new LiveEngine(activity);
        home = new LinkHome(dir.resolve("link.properties"), clock, engine);
        home.load();
        runner = new LinkRunner(engine, clock);
        page = new LinkPage(home, runner, activity, clock, "test", 0);
        fakeHomeAssistant = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fakeHomeAssistant.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] body = path.equals("/manifest.json") ? "{\"name\":\"Home Assistant\"}".getBytes(StandardCharsets.UTF_8) : new byte[0];
            if (path.startsWith("/api/webhook/")) {
                hookPath.set(path);
            }
            exchange.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
            if (body.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            }
            exchange.close();
        });
        fakeHomeAssistant.start();
    }

    @AfterEach
    void stop() {
        page.close();
        runner.stop();
        engine.close();
        fakeHomeAssistant.stop(0);
    }

    private String base() {
        return "http://127.0.0.1:" + page.port();
    }

    private String fakeAddress() {
        return "http://127.0.0.1:" + fakeHomeAssistant.getAddress().getPort();
    }

    private void signIn() throws Exception {
        String link = LinkPage.savedLink(dir).orElseThrow();
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(link)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(303, r.statusCode());
        String set = r.headers().firstValue("Set-Cookie").orElseThrow();
        assertTrue(set.contains("HttpOnly") && set.contains("SameSite=Strict"));
        cookie = set.substring(0, set.indexOf(';'));
    }

    private HttpResponse<String> call(String method, String path, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base() + path)).header("X-Knura-Request", "1")
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (cookie != null) {
            b.header("Cookie", cookie);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void servesThePageButNotTheApiWithoutSigningIn() throws Exception {
        HttpResponse<String> index = http.send(HttpRequest.newBuilder(URI.create(base() + "/")).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, index.statusCode());
        assertTrue(index.body().contains("Knura home link"));
        assertTrue(index.headers().firstValue("Content-Security-Policy").orElseThrow().contains("default-src 'none'"));
        assertEquals(200, http.send(HttpRequest.newBuilder(URI.create(base() + "/fonts/fonts.css")).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode(), "the fonts come from knura-core");
        assertEquals(401, call("GET", "/api/status", null).statusCode());
        HttpResponse<String> wrong = http.send(HttpRequest.newBuilder(URI.create(base() + "/signin?key=nope")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, wrong.statusCode());
    }

    @Test
    void theSignInLinkIsPrivate() throws Exception {
        Path file = dir.resolve(LinkPage.LINK_FILE);
        assertTrue(Files.exists(file));
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)));
        page.close();
        assertFalse(Files.exists(file), "closing the page deletes the link");
    }

    @Test
    void refusesOtherSitesAndOtherHostNames() throws Exception {
        signIn();
        HttpResponse<String> noHeader = http.send(HttpRequest.newBuilder(URI.create(base() + "/api/status"))
                .header("Cookie", cookie).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(403, noHeader.statusCode());
        HttpResponse<String> otherSite = http.send(HttpRequest.newBuilder(URI.create(base() + "/api/unpair"))
                .header("Cookie", cookie).header("X-Knura-Request", "1").header("Origin", "http://evil.example")
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(403, otherSite.statusCode());
        // A page that points its own name at 127.0.0.1 (DNS rebinding) sends that name as Host.
        try (Socket s = new Socket(InetAddress.getLoopbackAddress(), page.port())) {
            s.getOutputStream().write(("GET / HTTP/1.1\r\nHost: evil.example:" + page.port() + "\r\nConnection: close\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII));
            InputStream in = s.getInputStream();
            String head = new String(in.readNBytes(12), StandardCharsets.US_ASCII);
            assertEquals("HTTP/1.1 403", head);
        }
    }

    @Test
    void pairsAddsTestsAndRemovesConnectors() throws Exception {
        signIn();
        HttpResponse<String> status = call("GET", "/api/status", null);
        assertEquals(200, status.statusCode());
        assertTrue(status.body().contains("\"paired\":false"));

        String code = PairingCodeTest.code("ws://127.0.0.1:1/link", PairingCodeTest.OWNER, PairingCodeTest.TOKEN);
        assertEquals(400, call("POST", "/api/pair", "{\"code\":\"knura://link?nope\"}").statusCode());
        HttpResponse<String> paired = call("POST", "/api/pair", "{\"code\":\"" + code + "\"}");
        assertEquals(200, paired.statusCode(), paired.body());
        assertTrue(paired.body().contains("\"paired\":true"));
        assertTrue(paired.body().contains("\"owner\":\"" + PairingCodeTest.OWNER + "\""));
        assertFalse(paired.body().contains(PairingCodeTest.TOKEN), "the token never goes back to the page");
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("link-secrets.properties"))));

        // Home Assistant, with the webhook id from the automation.
        String hook = "knura-" + "0123456789abcdef".repeat(2);
        HttpResponse<String> ha = call("POST", "/api/connectors", "{\"type\":\"homeassistant\",\"id\":\"living-room\",\"url\":\""
                + fakeAddress() + "\",\"secret\":\"" + hook + "\"}");
        assertEquals(200, ha.statusCode(), ha.body());
        assertEquals(List.of("living-room"), List.copyOf(engine.connectorIds()));
        assertTrue(Files.readString(dir.resolve("knurgn-secrets.properties")).contains("living-room=" + hook));
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dir.resolve("knurgn-secrets.properties"))));

        // A webhook gets a new signing secret, shown once.
        HttpResponse<String> webhook = call("POST", "/api/connectors",
                "{\"type\":\"webhook\",\"id\":\"sheet\",\"url\":\"https://hooks.example.com/knura\"}");
        assertEquals(200, webhook.statusCode(), webhook.body());
        assertTrue(webhook.body().contains("\"secret\":\"whsec_"));

        HttpResponse<String> test = call("POST", "/api/connectors/living-room/test", null);
        assertEquals(200, test.statusCode(), test.body());
        assertTrue(test.body().contains("\"result\":\"delivered\""), test.body());
        assertEquals("/api/webhook/" + hook, hookPath.get());

        String after = call("GET", "/api/status", null).body();
        assertTrue(after.contains("\"id\":\"living-room\"") && after.contains("\"id\":\"sheet\""));
        assertFalse(after.contains(hook) || after.contains("whsec_"), "secrets never go back to the page");
        assertTrue(after.contains("\"test\":true"), "the test shows as the connector's latest result");

        assertEquals(404, call("DELETE", "/api/connectors/nope", null).statusCode());
        assertEquals(200, call("DELETE", "/api/connectors/sheet", null).statusCode());
        assertEquals(List.of("living-room"), List.copyOf(engine.connectorIds()));
        assertFalse(Files.readString(dir.resolve("knurgn-secrets.properties")).contains("sheet="));

        assertEquals(200, call("POST", "/api/unpair", null).statusCode());
        assertFalse(Files.exists(dir.resolve("link.properties")));
        assertFalse(Files.exists(dir.resolve("link-secrets.properties")));
        assertTrue(Files.exists(dir.resolve("knurgn.properties")), "connectors stay for the next pairing");
    }

    @Test
    void aBadConnectorChangesNothing() throws Exception {
        signIn();
        HttpResponse<String> bad = call("POST", "/api/connectors", "{\"type\":\"webhook\",\"id\":\"sheet\",\"url\":\"ftp://nope\"}");
        assertEquals(400, bad.statusCode());
        assertTrue(engine.connectorIds().isEmpty());
        assertFalse(Files.readString(dir.resolve("knurgn.properties")).contains("sheet"), "the file was put back");
        assertEquals(400, call("POST", "/api/connectors",
                "{\"type\":\"homeassistant\",\"id\":\"x\",\"url\":\"http://127.0.0.1:8123\",\"secret\":\"short\"}").statusCode());
    }

    @Test
    void findsHomeAssistant() throws Exception {
        signIn();
        page.guessHomeAssistantAt(List.of("http://127.0.0.1:1", fakeAddress()));
        HttpResponse<String> found = call("POST", "/api/find-home-assistant", null);
        assertEquals(200, found.statusCode());
        assertTrue(found.body().contains(fakeAddress()), found.body());
        page.guessHomeAssistantAt(List.of("http://127.0.0.1:1"));
        assertTrue(call("POST", "/api/find-home-assistant", null).body().contains("\"url\":null"));
    }

    @Test
    void pairingAgainKeepsTheOtherSettings() throws Exception {
        String first = PairingCodeTest.code("ws://127.0.0.1:1/link", PairingCodeTest.OWNER, PairingCodeTest.TOKEN);
        home.pair(first);
        Files.writeString(dir.resolve("link.properties"), "log.level=debug\n", java.nio.file.StandardOpenOption.APPEND);
        String token = "knlink_" + "B".repeat(43);
        LinkConfig again = home.pair(PairingCodeTest.code("ws://localhost:2/link", "zz9yy8xx7w", token));
        assertEquals("zz9yy8xx7w", again.owner());
        assertEquals(token, again.token());
        assertTrue(Files.readString(dir.resolve("link.properties")).contains("log.level=debug"));
    }

    @Test
    void newConnectorsJoinAnExplicitDashboardList() throws Exception {
        home.pair(PairingCodeTest.code("ws://127.0.0.1:1/link", PairingCodeTest.OWNER, PairingCodeTest.TOKEN));
        Files.writeString(dir.resolve("link.properties"), "dashboard.connectors=none\n", java.nio.file.StandardOpenOption.APPEND);
        home.putConnection("webhook", "sheet", "https://hooks.example.com/knura", null);
        assertEquals(java.util.Set.of("sheet"), home.offered());
        home.removeConnection("sheet");
        assertTrue(Files.readString(dir.resolve("link.properties")).contains("dashboard.connectors=none"));
        assertNotNull(home.config());
    }

    @Test
    void aPhoneAlertGetsARandomTopicOnNtfySh() throws Exception {
        String topic = home.putConnection("ntfy", "phone-alerts", "", null).orElseThrow();
        assertTrue(topic.matches("knura-[a-z0-9]{20}"), topic);
        assertTrue(home.connections().stream().anyMatch(c -> c.type().equals("ntfy") && c.url().equals("https://ntfy.sh")));
        assertTrue(home.offered().contains("phone-alerts"), "the dashboard can pick it");
        home.removeConnection("phone-alerts");
        assertTrue(home.connections().isEmpty());
    }
}
