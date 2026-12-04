package io.knura.link;

import io.knura.core.log.Redact;
import io.knura.knurgn.Knurgn;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

/**
 * What the setup page shows about the last while: recent taps and how each action ended, the
 * latest result for each connector, and the latest log lines. Kept in memory only, so it starts
 * empty each time knura-link starts. Log lines pass through {@link Redact}, like the log itself.
 */
final class Activity {
    static final int TAPS = 50;
    static final int LINES = 300;

    /** One tap and the result of each action it started, by connector id. */
    record Tap(Instant time, String uid, int counter, String name, Map<String, Result> results) {}

    /** How one action ended: {@code delivered}, {@code refused} or {@code expired}. */
    record Result(Instant time, String outcome, String detail, boolean test) {}

    private final Clock clock;
    private final Deque<Tap> taps = new ArrayDeque<>();
    private final Map<String, Result> last = new HashMap<>();
    private final Deque<String> lines = new ArrayDeque<>();
    private final Instant started;
    private long tapCount;
    private long failedCount;

    Activity(Clock clock) {
        this.clock = clock;
        this.started = clock.instant();
    }

    Instant started() {
        return started;
    }

    /** A verified tap arrived from the hosted account. */
    synchronized void tap(String uid, int counter, String name) {
        tapCount++;
        taps.addFirst(new Tap(clock.instant(), uid, counter, name, new LinkedHashMap<>()));
        while (taps.size() > TAPS) {
            taps.removeLast();
        }
    }

    /** How an action ended, from knurgN. Test events (counter 0) only update the connector. */
    synchronized void report(Knurgn.Report r) {
        String outcome = r.outcome().name().toLowerCase(Locale.ROOT);
        boolean test = r.event().counter() == 0;
        Result result = new Result(clock.instant(), outcome, r.detail(), test);
        last.put(r.connectorId(), result);
        if (test) {
            return;
        }
        if (r.outcome() != Knurgn.Outcome.DELIVERED) {
            failedCount++;
        }
        for (Tap t : taps) {
            if (t.uid().equals(r.event().uid()) && t.counter() == r.event().counter()) {
                t.results().put(r.connectorId(), result);
                return;
            }
        }
    }

    synchronized List<Tap> taps() {
        List<Tap> out = new ArrayList<>();
        for (Tap t : taps) {
            out.add(new Tap(t.time(), t.uid(), t.counter(), t.name(), Map.copyOf(t.results())));
        }
        return out;
    }

    synchronized Map<String, Result> last() {
        return Map.copyOf(last);
    }

    synchronized long tapCount() {
        return tapCount;
    }

    synchronized long failedCount() {
        return failedCount;
    }

    synchronized void line(String text) {
        lines.addLast(text);
        while (lines.size() > LINES) {
            lines.removeFirst();
        }
    }

    synchronized List<String> lines() {
        return List.copyOf(lines);
    }

    /** A log handler that keeps the latest lines for the page's Logs tab. */
    Handler logHandler(ZoneId zone) {
        DateTimeFormatter time = DateTimeFormatter.ofPattern("HH:mm:ss");
        java.util.logging.Formatter format = new java.util.logging.SimpleFormatter();
        return new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record == null || !isLoggable(record)) {
                    return;
                }
                String message;
                try {
                    message = format.formatMessage(record);
                } catch (RuntimeException e) {
                    message = record.getMessage();
                }
                if (record.getThrown() != null) {
                    message += " (" + record.getThrown().getClass().getSimpleName() + ")";
                }
                String level = switch (record.getLevel().intValue()) {
                    case 1000 -> "ERROR";
                    case 900 -> "WARN";
                    case 800 -> "INFO";
                    default -> "DEBUG";
                };
                line(LocalTime.ofInstant(record.getInstant(), zone).format(time) + " " + level + " "
                        + Redact.scrub(String.valueOf(message)));
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
    }
}
