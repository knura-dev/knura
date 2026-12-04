package io.knura.link;

import io.knura.knurgn.Delivery;
import io.knura.knurgn.Knurgn;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The knurgN engine taps run on. The setup page swaps in a new one each time it changes the
 * connectors, so changes never need a restart; actions the old engine already started finish
 * first. It also tells {@link Activity} about each tap and how each action ended.
 */
final class LiveEngine implements TapRelay.Actions, TapRelay.Chosen, AutoCloseable {
    private final AtomicReference<Knurgn> current = new AtomicReference<>();
    private final Activity activity;

    LiveEngine(Activity activity) {
        this.activity = activity;
    }

    /** Starts using {@code next}; the old engine is closed in the background. */
    void replace(Knurgn next) {
        next.watch(activity::report);
        Knurgn old = current.getAndSet(next);
        if (old != null) {
            Thread.ofVirtual().name("knurgn-retire").start(old::close);
        }
    }

    /** The connectors the current engine has, sorted; empty before the first one is loaded. */
    Set<String> connectorIds() {
        Knurgn k = current.get();
        return k == null ? Set.of() : k.connectorIds();
    }

    int knotCount() {
        Knurgn k = current.get();
        return k == null ? 0 : k.knotCount();
    }

    /**
     * Sends one test event to connector {@code id} and waits for its answer, or null when there is
     * no such connector. The event's counter is 0, which no real tap has.
     */
    Delivery tryConnector(String id, String uid) {
        Knurgn k = current.get();
        return k == null ? null : k.tryConnector(id, uid, "Test from the setup page");
    }

    @Override
    public int onVerifiedTap(String uid, int counter, Instant tappedAt, String name) {
        activity.tap(uid, counter, name);
        Knurgn k = current.get();
        return k == null ? 0 : k.onVerifiedTap(uid, counter, tappedAt, name);
    }

    @Override
    public int onVerifiedTap(String uid, int counter, Instant tappedAt, List<String> connectorIds, String name) {
        activity.tap(uid, counter, name);
        Knurgn k = current.get();
        return k == null ? 0 : k.onVerifiedTap(uid, counter, tappedAt, connectorIds, name);
    }

    @Override
    public void close() {
        Knurgn k = current.getAndSet(null);
        if (k != null) {
            k.close();
        }
    }
}
