package io.knura.knurgn;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class NtfyConnectorTest {
    static final String TOPIC = "knura-7f3k9q2m8x4w1t6v";
    static final Secret TOPIC_SECRET = NtfyConnector.parseTopic("phone", TOPIC);
    static final ZoneId CHICAGO = ZoneId.of("America/Chicago");
    // 2026-12-13T01:42Z is 7:42 PM on Dec 12 in Chicago.
    static final Instant TAPPED = Instant.parse("2026-12-13T01:42:00Z");
    static final TapEvent EVENT = TapEvent.of("042D6B02936980", 61, "pantry", TAPPED, "Pantry", new Tapper("pixel-9", false));

    static NtfyConnector connector(URI server, Secret token, NtfyConnector.Look look) {
        return new NtfyConnector("phone", server, TOPIC_SECRET, token, look, CHICAGO, Locale.US);
    }

    static URI root(Receiver receiver) {
        return URI.create("http://127.0.0.1:" + receiver.url().getPort());
    }

    @Test
    void publishesJsonToServerRoot() throws Exception {
        try (Receiver receiver = new Receiver(call -> 200)) {
            Delivery d = connector(root(receiver), null, NtfyConnector.Look.defaults()).deliver(EVENT, Duration.ofSeconds(5));
            assertEquals(Delivery.Status.DELIVERED, d.status());

            Receiver.Request r = receiver.next(1000);
            assertEquals("POST", r.method());
            assertEquals("/", r.path(), "the topic must not be in the address");
            assertEquals("application/json", r.headers().get("content-type"));
            assertEquals("null", r.headers().get("authorization"));
            assertEquals("{\"topic\":\"" + TOPIC + "\",\"title\":\"Knura\",\"message\":\"Pantry was tapped at 7:42 PM\","
                    + "\"priority\":3}", r.body());
        }
    }

    @Test
    void sendsKnurdsOwnAlertsWithTheirOwnLook() throws Exception {
        try (Receiver receiver = new Receiver(call -> 200)) {
            NtfyConnector c = connector(root(receiver), null, new NtfyConnector.Look("Dog", "{name} fed", "min", List.of("dog")));
            Delivery d = c.alert(new Alerting.Alert("A tap failed checking", "It may be a\ncopied tag.", "high",
                    List.of("warning")), Duration.ofSeconds(5));
            assertEquals(Delivery.Status.DELIVERED, d.status());
            assertEquals("{\"topic\":\"" + TOPIC + "\",\"title\":\"A tap failed checking\",\"message\":\"It may be acopied tag.\","
                    + "\"priority\":4,\"tags\":[\"warning\"]}", receiver.next(1000).body());
        }
    }

    @Test
    void sendsTokenAndLook() throws Exception {
        Secret token = NtfyConnector.parseToken("phone", "tk_AgQdq7mVBoFD37zQVN29RhuMzNIz2");
        NtfyConnector.Look look = new NtfyConnector.Look("{name}", "Fed by {phone} at {time} ({knot})", "high",
                List.of("dog"));
        try (Receiver receiver = new Receiver(call -> 200)) {
            connector(root(receiver), token, look).deliver(EVENT, Duration.ofSeconds(5));
            Receiver.Request r = receiver.next(1000);
            assertEquals("Bearer tk_AgQdq7mVBoFD37zQVN29RhuMzNIz2", r.headers().get("authorization"));
            assertEquals("{\"topic\":\"" + TOPIC + "\",\"title\":\"Pantry\",\"message\":\"Fed by pixel-9 at 7:42 PM"
                    + " (pantry)\",\"priority\":4,\"tags\":[\"dog\"]}", r.body());
        }
    }

    @Test
    void saysLittleAndKeepsItPlain() {
        NtfyConnector c = connector(URI.create("https://ntfy.sh"), null, NtfyConnector.Look.defaults());
        String body = c.body(EVENT);
        assertFalse(body.contains("042D6B02936980"), "no UID: " + body);
        assertFalse(body.contains("61"), "no counter: " + body);

        TapEvent odd = TapEvent.of("042D6B02936980", 62, "pantry", TAPPED, "Pan\ntry\u0007 \"x\"");
        assertTrue(c.body(odd).contains("\"message\":\"Pantry \\\"x\\\" was tapped at 7:42 PM\""), c.body(odd));

        TapEvent noName = TapEvent.of("042D6B02936980", 63, "pantry", TAPPED);
        assertEquals("pantry was tapped at 7:42 PM by a phone",
                c.fill("{name} was tapped at {time} by {phone}", noName, NtfyConnector.MAX_MESSAGE));

        TapEvent longName = TapEvent.of("042D6B02936980", 64, "pantry", TAPPED, "x".repeat(300));
        assertEquals(NtfyConnector.MAX_MESSAGE, c.fill("{name}", longName, NtfyConnector.MAX_MESSAGE).length());

        TapEvent test = TapEvent.of("042D6B02936980", 0, "042D6B02936980", TAPPED, "Pantry");
        assertTrue(c.body(test).contains("\"message\":\"Test: Pantry was tapped"), c.body(test));
    }

    @Test
    void sortsAnswers() throws Exception {
        try (Receiver busy = new Receiver(call -> 429); Receiver denied = new Receiver(call -> 403);
                Receiver moved = new Receiver(call -> 302)) {
            NtfyConnector.Look look = NtfyConnector.Look.defaults();
            assertEquals(Delivery.Status.FAILED, connector(root(busy), null, look).deliver(EVENT, Duration.ofSeconds(5)).status());
            assertEquals(Delivery.Status.REFUSED, connector(root(denied), null, look).deliver(EVENT, Duration.ofSeconds(5)).status());
            assertEquals(Delivery.Status.REFUSED, connector(root(moved), null, look).deliver(EVENT, Duration.ofSeconds(5)).status());
            assertEquals(1, moved.calls(), "redirects are never followed");
        }
    }

    @Test
    void checksAddress() {
        for (String ok : new String[] {"https://ntfy.sh", "https://ntfy.sh/", "http://192.168.1.20:2586",
                "http://localhost:2586", "https://ntfy.example.com:8443"}) {
            assertDoesNotThrow(() -> NtfyConnector.checkUrl("phone", URI.create(ok)), ok);
        }
        for (String bad : new String[] {"http://ntfy.sh", "https://ntfy.sh/" + TOPIC, "https://ntfy.sh/?auth=x",
                "https://user:pw@ntfy.sh", "ftp://ntfy.sh", "ntfy.sh", "http://ntfy.local:2586"}) {
            assertThrows(IllegalArgumentException.class, () -> NtfyConnector.checkUrl("phone", URI.create(bad)), bad);
        }
    }

    @Test
    void checksTopicTokenAndLookWithoutShowingSecrets() {
        IllegalArgumentException shortTopic = assertThrows(IllegalArgumentException.class,
                () -> new NtfyConnector("phone", URI.create("https://ntfy.sh"), NtfyConnector.parseTopic("phone", "alerts"),
                        null, NtfyConnector.Look.defaults(), CHICAGO, Locale.US));
        assertTrue(shortTopic.getMessage().contains("at least 16"), shortTopic.getMessage());
        assertFalse(shortTopic.getMessage().contains("alerts\""), shortTopic.getMessage());
        // A token locks the topic, so a short one is fine then.
        assertDoesNotThrow(() -> new NtfyConnector("phone", URI.create("https://ntfy.sh"),
                NtfyConnector.parseTopic("phone", "alerts"), NtfyConnector.parseToken("phone", "tk_AgQdq7mVBoFD37zQ"),
                NtfyConnector.Look.defaults(), CHICAGO, Locale.US));

        for (String bad : new String[] {"has space in it", "slash/topic", "x".repeat(65), ""}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> NtfyConnector.parseTopic("phone", bad));
            assertTrue(bad.isEmpty() || !e.getMessage().contains(bad), e.getMessage());
        }
        IllegalArgumentException badToken = assertThrows(IllegalArgumentException.class,
                () -> NtfyConnector.parseToken("phone", "secret-password-123"));
        assertFalse(badToken.getMessage().contains("secret-password-123"), badToken.getMessage());
        assertFalse(TOPIC_SECRET.toString().contains(TOPIC));

        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.checkLook("phone",
                new NtfyConnector.Look("Knura", "{name} at {when}", "default", List.of())));
        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.checkLook("phone",
                new NtfyConnector.Look("Knura", "{name}", "loud", List.of())));
        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.checkLook("phone",
                new NtfyConnector.Look("x".repeat(81), "{name}", "default", List.of())));
        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.checkLook("phone",
                new NtfyConnector.Look("Knura", " ", "default", List.of())));
        assertEquals(List.of("dog", "seedling"), NtfyConnector.parseTags("phone", " Dog, seedling ,"));
        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.parseTags("phone", "dog food"));
        assertThrows(IllegalArgumentException.class, () -> NtfyConnector.parseTags("phone", "a,b,c,d,e,f"));
    }
}
