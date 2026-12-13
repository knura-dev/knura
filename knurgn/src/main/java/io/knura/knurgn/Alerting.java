package io.knura.knurgn;

import java.time.Duration;
import java.util.List;

/**
 * A connector that can also send a plain alert that isn't a tap, like knurd's security and health
 * alerts ("A tap failed checking"). Only {@link NtfyConnector} does today.
 */
public interface Alerting {
    /**
     * One alert: a short title and message in plain text, an ntfy priority name ({@code min},
     * {@code low}, {@code default}, {@code high} or {@code urgent}) and emoji tags.
     */
    record Alert(String title, String message, String priority, List<String> tags) {
        public Alert {
            tags = List.copyOf(tags);
        }
    }

    /** Sends {@code alert} once and waits up to {@code timeout} for the answer. */
    Delivery alert(Alert alert, Duration timeout);
}
