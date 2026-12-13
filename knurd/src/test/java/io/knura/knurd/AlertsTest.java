package io.knura.knurd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.knura.knurgn.Alerting.Alert;
import io.knura.knurgn.Delivery;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class AlertsTest {
    private static final String UID = "04516B02936980";
    private final AdminServerTest.MutableClock clock = new AdminServerTest.MutableClock(Instant.parse("2026-12-13T19:42:00Z"));
    private final List<String> sentTo = new ArrayList<>();
    private final List<Alert> sent = new ArrayList<>();
    private final Alerts alerts = new Alerts((id, a) -> {
        sentTo.add(id);
        sent.add(a);
        return Delivery.delivered("HTTP 200");
    }, uid -> uid.equals(UID) ? "Pantry" : null, () -> "Our house", clock, ZoneOffset.UTC, new Direct());

    @Test
    void offUntilAConnectorIsChosen() {
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "MAC does not match"));
        assertTrue(sent.isEmpty());
        alerts.use(new Alerts.Settings("phone-alerts", EnumSet.allOf(Alerts.Event.class)));
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "MAC does not match"));
        assertEquals(List.of("phone-alerts"), sentTo);
        assertEquals("A tap failed checking", sent.get(0).title());
        assertTrue(sent.get(0).message().contains("(MAC does not match)"), sent.get(0).message());
        assertEquals("high", sent.get(0).priority());
    }

    @Test
    void aReusedLinkNamesTheTagButNeverItsUidOrCounter() {
        alerts.use(new Alerts.Settings("phone-alerts", EnumSet.allOf(Alerts.Event.class)));
        alerts.tap(new TapResult(TapResult.Status.REPLAY, UID, 4321, "counter already used"));
        String m = sent.get(0).message();
        assertTrue(m.contains("Pantry") && m.contains("Nothing ran"), m);
        assertFalse(m.contains(UID) || m.contains("4321"), m);
        alerts.tap(new TapResult(TapResult.Status.REPLAY, "04AAAAAAAAAAAA", 7, null));
        assertTrue(sent.get(1).message().contains("one of your tags"), "an unnamed tag isn't named by UID");
        alerts.tap(new TapResult(TapResult.Status.OK, UID, 4322, null));
        alerts.tap(TapResult.failed(TapResult.Status.MALFORMED, "bad"));
        assertEquals(2, sent.size(), "good and malformed taps send nothing");
    }

    @Test
    void rateLimitedPerEventAndTagAndPerHour() {
        alerts.use(new Alerts.Settings("phone-alerts", EnumSet.allOf(Alerts.Event.class)));
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "x"));
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "x"));
        assertEquals(1, sent.size(), "one per 10 minutes for the same event");
        alerts.tap(new TapResult(TapResult.Status.REPLAY, UID, 5, null));
        assertEquals(2, sent.size(), "another event still gets through");
        clock.advance(Duration.ofMinutes(10));
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "x"));
        assertEquals(3, sent.size());

        for (int i = 0; i < 40; i++) {
            alerts.tap(new TapResult(TapResult.Status.REPLAY, String.format("04%012X", i), 1, null));
        }
        assertEquals(Alerts.MAX_PER_WINDOW, sent.size(), "at most 20 an hour");
        clock.advance(Duration.ofHours(1));
        alerts.tap(new TapResult(TapResult.Status.REPLAY, "04FFFFFFFFFFFF", 1, null));
        assertEquals(Alerts.MAX_PER_WINDOW + 1, sent.size());
    }

    @Test
    void aHeldBackAlertSaysSoInTheLogWithoutTheUid() {
        List<String> lines = new ArrayList<>();
        java.util.logging.Logger log = java.util.logging.Logger.getLogger("knurd");
        java.util.logging.Handler h = new java.util.logging.Handler() {
            @Override
            public void publish(java.util.logging.LogRecord r) {
                lines.add(r.getMessage());
            }

            @Override
            public void flush() { }

            @Override
            public void close() { }
        };
        log.addHandler(h);
        try {
            alerts.use(new Alerts.Settings("phone-alerts", EnumSet.allOf(Alerts.Event.class)));
            alerts.tap(new TapResult(TapResult.Status.REPLAY, UID, 5, null));
            clock.advance(Duration.ofMinutes(2));
            alerts.tap(new TapResult(TapResult.Status.REPLAY, UID, 5, null));
            String held = lines.stream().filter(l -> l.startsWith("held back")).findFirst().orElseThrow();
            assertTrue(held.contains("replayed alert") && held.contains("next one can go at"), held);
            assertFalse(held.contains(UID), held);
        } finally {
            log.removeHandler(h);
        }
    }

    @Test
    void onlyTheChosenEvents() {
        alerts.use(new Alerts.Settings("phone-alerts", EnumSet.of(Alerts.Event.RESTARTED)));
        alerts.tap(TapResult.failed(TapResult.Status.REJECTED, "x"));
        alerts.started(null);
        assertEquals(1, sent.size());
        assertEquals("Knura started", sent.get(0).title());
        assertTrue(sent.get(0).message().startsWith("Our house started at "), sent.get(0).message());
    }

    @Test
    void settingsAreReadFromKnurdProperties() {
        Properties p = new Properties();
        assertEquals(null, Alerts.Settings.from(p).connector(), "off by default");
        p.setProperty("alerts.connector", "phone-alerts");
        assertEquals(EnumSet.allOf(Alerts.Event.class), Alerts.Settings.from(p).events(), "every event unless chosen");
        p.setProperty("alerts.events", " replayed, backup ");
        Alerts.Settings s = Alerts.Settings.from(p);
        assertEquals(EnumSet.of(Alerts.Event.REPLAYED, Alerts.Event.BACKUP), s.events());
        assertEquals("replayed,backup", s.eventsText());
        p.setProperty("alerts.events", "none");
        assertEquals("none", Alerts.Settings.from(p).eventsText());
        p.setProperty("alerts.events", "rejected,unlocked");
        assertThrows(IllegalArgumentException.class, () -> Alerts.Settings.from(p));
    }

    /** Runs each alert on the calling thread, so tests see it at once. */
    private static final class Direct extends AbstractExecutorService {
        private boolean shut;

        @Override
        public void execute(Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
            shut = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shut = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return shut;
        }

        @Override
        public boolean isTerminated() {
            return shut;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }
}
