package io.knura.knurd;

import io.knura.knurgn.Alerting.Alert;
import io.knura.knurgn.Delivery;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * knurd's own security and health alerts, sent to the owner's phone through an ntfy connector
 * ({@code alerts.connector} in knurd.properties): a tap that failed checking, an old tap link
 * opened again, knurd starting, and a master key with no backup.
 *
 * <p>These are separate from tag actions: they say something about knurd, not "this tag was
 * tapped", and they never carry a tag's UID, tap number or link. They are rate limited so a
 * flood of bad taps can't flood a phone: at most one per event (and tag) every 10 minutes, and 20
 * an hour in all. Sending happens on its own thread, so a slow ntfy server never holds up a tap.
 */
final class Alerts implements AutoCloseable {
    private static final Logger LOG = System.getLogger("knurd");

    static final String CONNECTOR_SETTING = "alerts.connector";
    static final String EVENTS_SETTING = "alerts.events";
    static final Duration SAME_EVENT = Duration.ofMinutes(10);
    static final Duration WINDOW = Duration.ofHours(1);
    static final int MAX_PER_WINDOW = 20;
    static final Duration BACKUP_REMINDER = Duration.ofDays(7);

    /** What can send an alert, by the name used in {@code alerts.events}. */
    enum Event {
        REJECTED("rejected"), REPLAYED("replayed"), RESTARTED("restarted"), BACKUP("backup");

        final String setting;

        Event(String setting) {
            this.setting = setting;
        }

        static Event of(String setting) {
            for (Event e : values()) {
                if (e.setting.equals(setting)) {
                    return e;
                }
            }
            return null;
        }
    }

    /** Where alerts go (a connector id, or null for off) and which events send one. */
    record Settings(String connector, Set<Event> events) {
        static final Settings OFF = new Settings(null, EnumSet.allOf(Event.class));

        Settings {
            events = events.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(EnumSet.copyOf(events));
        }

        boolean on(Event e) {
            return connector != null && events.contains(e);
        }

        /** From knurd.properties. Without {@code alerts.events}, every event sends one. */
        static Settings from(Properties p) {
            String connector = p.getProperty(CONNECTOR_SETTING, "").trim();
            String list = p.getProperty(EVENTS_SETTING);
            return new Settings(connector.isEmpty() ? null : connector, list == null ? EnumSet.allOf(Event.class) : events(list));
        }

        /** {@code rejected,replayed,...}; {@code none} or empty is none. */
        static Set<Event> events(String list) {
            Set<Event> out = EnumSet.noneOf(Event.class);
            for (String s : list.split(",")) {
                String name = s.trim().toLowerCase(Locale.ROOT);
                if (name.isEmpty() || name.equals("none")) {
                    continue;
                }
                Event e = Event.of(name);
                if (e == null) {
                    throw new IllegalArgumentException("alerts.events: " + name
                            + " isn't one of rejected, replayed, restarted, backup");
                }
                out.add(e);
            }
            return out;
        }

        /** As written in knurd.properties. */
        String eventsText() {
            if (events.isEmpty()) {
                return "none";
            }
            StringBuilder b = new StringBuilder();
            for (Event e : events) {
                b.append(b.isEmpty() ? "" : ",").append(e.setting);
            }
            return b.toString();
        }
    }

    /** Sends one alert through a connector; returns null when there is no such connector. */
    @FunctionalInterface
    interface Sender {
        Delivery send(String connector, Alert alert);
    }

    private final Sender sender;
    private final Function<String, String> names;
    private final Supplier<String> home;
    private final Clock clock;
    private final DateTimeFormatter time;
    private final ExecutorService workers;
    private final ScheduledExecutorService reminders = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "knurd-alerts");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, Instant> lastSent = new HashMap<>();
    private final ArrayDeque<Instant> sentInWindow = new ArrayDeque<>();
    private volatile Settings settings = Settings.OFF;

    /**
     * @param names the name the owner gave a tag, by UID, or null
     * @param home this knurd's name, for "Knura started" ("Our house")
     */
    Alerts(Sender sender, Function<String, String> names, Supplier<String> home, Clock clock, ZoneId zone,
            ExecutorService workers) {
        this.sender = sender;
        this.names = names;
        this.home = home;
        this.clock = clock;
        this.time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()).withZone(zone);
        this.workers = workers;
    }

    Alerts(Sender sender, Function<String, String> names, Supplier<String> home) {
        this(sender, names, home, Clock.systemUTC(), ZoneId.systemDefault(), Executors.newVirtualThreadPerTaskExecutor());
    }

    void use(Settings next) {
        settings = next == null ? Settings.OFF : next;
    }

    Settings settings() {
        return settings;
    }

    /** Called for every tap knurd answers: a failed check or a reused link may send an alert. */
    void tap(TapResult r) {
        switch (r.status()) {
            case REJECTED -> send(Event.REJECTED, "rejected", new Alert("A tap failed checking",
                    "A tap at " + now() + " didn't check out" + (r.detail() == null ? "" : " (" + r.detail() + ")")
                            + ". It may be a copied or fake tag.", "high", List.of("warning")));
            case REPLAY -> {
                String name = r.uid() == null ? null : names.apply(r.uid());
                send(Event.REPLAYED, "replayed:" + r.uid(), new Alert("An old tap link was opened again",
                        "An old tap link for " + (name == null || name.isBlank() ? "one of your tags" : name)
                                + " was opened at " + now() + ". Often a phone reopening an old tab; sometimes a copied link."
                                + " Nothing ran.", "default", List.of("eyes")));
            }
            default -> { }
        }
    }

    /**
     * knurd just started: says so, and while {@code noBackup} says the master key has no backup,
     * reminds the owner now and once a week until there is one.
     */
    void started(Supplier<Boolean> noBackup) {
        String name = home.get();
        send(Event.RESTARTED, "restarted", new Alert("Knura started",
                (name == null || name.isBlank() ? "Knura" : name) + " started at " + now()
                        + ". If you didn't restart it, the computer may have rebooted or Knura crashed.",
                "low", List.of("arrows_counterclockwise")));
        if (noBackup != null) {
            Runnable check = () -> {
                try {
                    if (Boolean.TRUE.equals(noBackup.get())) {
                        send(Event.BACKUP, "backup", new Alert("Your master key has no backup",
                                "Every tag depends on it. Make a backup file on the dashboard, under Keys and backup.",
                                "default", List.of("key")));
                    }
                } catch (RuntimeException e) {
                    LOG.log(Level.DEBUG, "couldn't check the backup for an alert", e);
                }
            };
            reminders.scheduleAtFixedRate(check, 5, BACKUP_REMINDER.toSeconds(), TimeUnit.SECONDS);
        }
    }

    /** Sends a made-up alert now, for the dashboard's "Send a test alert". Not rate limited. */
    Delivery test(String connector) {
        Delivery d = sender.send(connector, new Alert("Test: security alerts work",
                "This is how Knura will tell you when something looks wrong.", "default", List.of("white_check_mark")));
        return d == null ? Delivery.refused("there's no connector named " + connector) : d;
    }

    private void send(Event event, String key, Alert alert) {
        Settings s = settings;
        if (!s.on(event) || !allowed(event, key)) {
            return;
        }
        String connector = s.connector();
        workers.execute(() -> {
            Delivery d = sender.send(connector, alert);
            if (d == null) {
                LOG.log(Level.WARNING, "alerts.connector is " + connector + ", but there is no connector with that name");
            } else if (d.status() != Delivery.Status.DELIVERED) {
                LOG.log(Level.WARNING, "a " + event.setting + " alert didn't reach " + connector + ": " + d.detail());
            } else {
                LOG.log(Level.DEBUG, "sent a " + event.setting + " alert to " + connector);
            }
        });
    }

    /**
     * At most one alert per key every {@link #SAME_EVENT}, and {@link #MAX_PER_WINDOW} an hour. A held back alert
     * says so in the log (by its kind, never the key, which can hold a UID), so a quiet phone doesn't look broken.
     */
    private synchronized boolean allowed(Event event, String key) {
        Instant now = clock.instant();
        Instant last = lastSent.get(key);
        if (last != null && now.isBefore(last.plus(SAME_EVENT))) {
            LOG.log(Level.INFO, "held back a " + event.setting + " alert: one was sent at " + time.format(last)
                    + " (at most one every " + SAME_EVENT.toMinutes() + " minutes), next one can go at "
                    + time.format(last.plus(SAME_EVENT)));
            return false;
        }
        while (!sentInWindow.isEmpty() && !now.isBefore(sentInWindow.peekFirst().plus(WINDOW))) {
            sentInWindow.pollFirst();
        }
        if (sentInWindow.size() >= MAX_PER_WINDOW) {
            LOG.log(Level.INFO, "held back a " + event.setting + " alert: " + MAX_PER_WINDOW
                    + " were sent in the last hour, next one can go at " + time.format(sentInWindow.peekFirst().plus(WINDOW)));
            return false;
        }
        if (lastSent.size() > 1000) {
            lastSent.values().removeIf(t -> !now.isBefore(t.plus(SAME_EVENT)));
        }
        lastSent.put(key, now);
        sentInWindow.addLast(now);
        return true;
    }

    private String now() {
        return time.format(clock.instant()).replace(' ', ' ');
    }

    @Override
    public void close() {
        reminders.shutdownNow();
        workers.shutdown();
    }
}
