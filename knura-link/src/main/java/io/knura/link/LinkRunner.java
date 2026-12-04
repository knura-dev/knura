package io.knura.link;

import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;

/**
 * Runs the connection to the hosted account in the background, and remembers how it's going for
 * the setup page: starting it after pairing, restarting it after pairing again, stopping it on
 * unpair, and reconnecting when the connectors change.
 */
final class LinkRunner implements LinkClient.Watcher {
    private static final System.Logger LOG = System.getLogger("knura-link");

    enum State {
        UNPAIRED,
        CONNECTING,
        CONNECTED,
        /** The hosted account turned this home link's login down: pair again. */
        REFUSED,
        /** Lost the connection; trying again by itself. */
        OFFLINE
    }

    /** The state, when it began, and why, for OFFLINE and REFUSED. */
    record Status(State state, Instant since, String why) {}

    private final LiveEngine engine;
    private final Clock clock;
    private volatile Status status;
    private Thread thread;
    private LinkClient client;
    private TapRelay relay;

    LinkRunner(LiveEngine engine, Clock clock) {
        this.engine = engine;
        this.clock = clock;
        this.status = new Status(State.UNPAIRED, clock.instant(), null);
    }

    Status status() {
        return status;
    }

    /** Connects with {@code config}, offering {@code offered}; stops any earlier connection first. */
    synchronized void start(LinkConfig config, Set<String> offered) {
        stop();
        relay = new TapRelay(engine, engine, offered);
        client = new LinkClient(config, relay, this);
        status = new Status(State.CONNECTING, clock.instant(), null);
        LOG.log(Level.INFO, "the dashboard can choose " + (offered.isEmpty() ? "no connectors" : String.join(", ", offered)));
        LinkClient c = client;
        thread = Thread.ofPlatform().name("knura-link").daemon(true).start(() -> {
            try {
                c.run();
            } catch (LinkClient.RefusedException e) {
                LOG.log(Level.ERROR, e.getMessage());
                status = new Status(State.REFUSED, clock.instant(), e.getMessage());
            } catch (InterruptedException e) {
                // stopped
            }
        });
    }

    /** Stops the connection, as on unpair. */
    synchronized void stop() {
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            thread = null;
            client = null;
            relay = null;
        }
        status = new Status(State.UNPAIRED, clock.instant(), null);
    }

    /** Offers a new list of connectors; reconnects to send it if it changed. */
    synchronized void offer(Set<String> offered) {
        if (relay == null || relay.offered().equals(Set.copyOf(offered))) {
            return;
        }
        relay.offer(offered);
        LOG.log(Level.INFO, "the dashboard can choose " + (offered.isEmpty() ? "no connectors" : String.join(", ", offered)));
        client.reconnect();
    }

    synchronized Set<String> offered() {
        return relay == null ? Set.of() : relay.offered();
    }

    @Override
    public void connected() {
        status = new Status(State.CONNECTED, clock.instant(), null);
    }

    @Override
    public void disconnected(String why) {
        Status s = status;
        if (s.state() == State.UNPAIRED || s.state() == State.REFUSED) {
            return;
        }
        // Keep the time it first went offline while it retries.
        status = s.state() == State.OFFLINE ? s : new Status(State.OFFLINE, clock.instant(), why);
    }
}
