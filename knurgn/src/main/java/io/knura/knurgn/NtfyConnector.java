package io.knura.knurgn;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends a push notification to a phone through <a href="https://ntfy.sh">ntfy</a>, an open-source
 * push service you can use for free at ntfy.sh or run yourself. Each tap is one JSON POST to the
 * server's address, which ntfy passes on to every phone subscribed to the topic in the ntfy app:
 *
 * <pre>{@code
 * {"topic":"knura-7f3k9q2m8x4w1t6v","title":"Knura","message":"Pantry was tapped at 7:42 PM",
 *  "priority":3,"tags":["bell"]}
 * }</pre>
 *
 * <p>On ntfy.sh anyone who knows a topic can read its messages and send to it, so the topic is a
 * key: it lives in the secrets file, must be at least {@value #MIN_OPEN_TOPIC} characters unless an
 * access token locks it, and is never logged. It goes in the request body, not the address, so it
 * doesn't show up in proxy logs either. An access token (for a self-hosted server or a paid
 * ntfy.sh account) is sent as {@code Authorization: Bearer}.
 *
 * <p>The notification says as little as it can, because ntfy.sh is not end-to-end encrypted and
 * keeps messages for a while for phones that were offline: only the title and message the owner
 * chose, filled in with the tag's name, the tap's time and which paired phone tapped. Never the
 * tag's UID, its counter or a tap link. It is plain text (no Markdown), with control characters
 * removed. It never has ntfy action buttons: a button pressed on a phone is not a verified tap, so
 * it must never be able to run anything.
 *
 * <p>Like webhooks, the server address must use HTTPS unless it is this computer or a private
 * network address written as numbers, and redirects are never followed.
 */
public final class NtfyConnector implements Connector, Alerting {
    /** Shortest topic accepted when no access token locks it. */
    static final int MIN_OPEN_TOPIC = 16;
    static final int MAX_TITLE = 80;
    static final int MAX_MESSAGE = 200;
    static final String DEFAULT_TITLE = "Knura";
    static final String DEFAULT_MESSAGE = "{name} was tapped at {time}";
    static final List<String> PLACEHOLDERS = List.of("name", "knot", "time", "phone");
    static final Map<String, Integer> PRIORITIES = Map.of("min", 1, "low", 2, "default", 3, "high", 4, "urgent", 5);

    private static final Pattern TOPIC = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern TOKEN = Pattern.compile("tk_[A-Za-z0-9]{8,64}");
    private static final Pattern TAG = Pattern.compile("[a-z0-9_+-]{1,32}");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]*)}");
    private static final int MAX_TAGS = 5;

    /**
     * What the notification looks like: title and message may use {@code {name}}, {@code {knot}},
     * {@code {time}} and {@code {phone}}; priority is a key of {@link #PRIORITIES}; tags are ntfy
     * emoji short names such as {@code dog}.
     */
    public record Look(String title, String message, String priority, List<String> tags) {
        public static Look defaults() {
            return new Look(DEFAULT_TITLE, DEFAULT_MESSAGE, "default", List.of());
        }
    }

    private final String id;
    private final URI publish;
    private final Secret topic;
    private final Secret token;
    private final Look look;
    private final DateTimeFormatter time;
    private final HttpClient http;

    /**
     * @param token the access token, or null when the topic isn't locked
     * @param zone the time zone {@code {time}} is shown in, normally this computer's
     */
    public NtfyConnector(String id, URI server, Secret topic, Secret token, Look look, ZoneId zone, Locale locale) {
        checkUrl(id, server);
        checkLook(id, look);
        if (token == null && topic.value().length < MIN_OPEN_TOPIC) {
            throw new IllegalArgumentException("the ntfy topic for " + id + " must be at least " + MIN_OPEN_TOPIC
                    + " characters, because anyone who guesses it can read your alerts; make one with:"
                    + " echo knura-$(openssl rand -hex 10)");
        }
        if (server.getScheme().equalsIgnoreCase("http") && !isThisComputer(server.getHost())) {
            System.getLogger("knurgn").log(System.Logger.Level.WARNING, "ntfy.{0}.url is plain http, so anyone on your"
                    + " network who can see its traffic can read the topic and your alerts; use https if the server"
                    + " has it", id);
        }
        this.id = id;
        // ntfy takes JSON messages at the server's root address.
        this.publish = server.resolve("/");
        this.topic = topic;
        this.token = token;
        this.look = look;
        this.time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).withZone(zone);
        this.http = WebhookConnector.client();
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String type() {
        return "ntfy";
    }

    @Override
    public Delivery deliver(TapEvent event, Duration timeout) {
        return publish(body(event), timeout);
    }

    /**
     * Sends one of knurd's own alerts with this connector's server, topic and token. Its look
     * (title, message, priority, tags) comes from the alert, not from this connector's settings.
     */
    @Override
    public Delivery alert(Alert alert, Duration timeout) {
        if (!PRIORITIES.containsKey(alert.priority())) {
            throw new IllegalArgumentException("unknown priority " + alert.priority());
        }
        return publish(json(plain(alert.title(), MAX_TITLE), plain(alert.message(), MAX_MESSAGE), alert.priority(),
                alert.tags()), timeout);
    }

    private Delivery publish(String body, Duration timeout) {
        HttpRequest.Builder request = HttpRequest.newBuilder(publish)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("User-Agent", "knurgN");
        if (token != null) {
            request.header("Authorization", "Bearer " + new String(token.value(), StandardCharsets.US_ASCII));
        }
        return WebhookConnector.send(http, request.POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    /** The JSON body ntfy publishes. A test from the dashboard (counter 0) says so in the message. */
    String body(TapEvent event) {
        String title = fill(look.title(), event, MAX_TITLE);
        String message = fill(look.message(), event, MAX_MESSAGE);
        if (event.counter() == 0) {
            message = "Test: " + message;
        }
        return json(title, message, look.priority(), look.tags());
    }

    private String json(String title, String message, String priority, List<String> tags) {
        StringBuilder json = new StringBuilder("{\"topic\":")
                .append(WebhookConnector.quote(new String(topic.value(), StandardCharsets.US_ASCII)))
                .append(",\"title\":").append(WebhookConnector.quote(title))
                .append(",\"message\":").append(WebhookConnector.quote(message))
                .append(",\"priority\":").append(PRIORITIES.get(priority));
        if (!tags.isEmpty()) {
            json.append(",\"tags\":[");
            for (int i = 0; i < tags.size(); i++) {
                json.append(i == 0 ? "" : ",").append(WebhookConnector.quote(tags.get(i)));
            }
            json.append(']');
        }
        return json.append('}').toString();
    }

    /** {@code template} with its placeholders filled in, made plain and cut to {@code max} characters. */
    String fill(String template, TapEvent event, int max) {
        String name = event.name() != null && !event.name().isBlank() ? event.name() : event.knot();
        String phone = event.tapper() == null ? "a phone" : event.tapper().phone();
        // Some locales put a narrow no-break space before AM/PM; a plain space reads the same everywhere.
        String when = time.format(event.tappedAt()).replace(' ', ' ');
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String value = switch (m.group(1)) {
                case "name" -> name;
                case "knot" -> event.knot();
                case "time" -> when;
                case "phone" -> phone;
                default -> m.group();
            };
            m.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        m.appendTail(out);
        return plain(out.toString(), max);
    }

    /** {@code text} without control characters, trimmed and cut to {@code max} characters. */
    static String plain(String text, int max) {
        String plain = text.codePoints()
                .filter(c -> c >= 0x20 && c != 0x7f && !(c >= 0x80 && c < 0xa0))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString().strip();
        return plain.length() <= max ? plain : plain.substring(0, max - 1).strip() + "…";
    }

    /** Reads a topic from the secrets file. */
    static Secret parseTopic(String connectorId, String text) {
        String trimmed = text.trim();
        if (!TOPIC.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("the ntfy topic for " + connectorId
                    + " must be 1 to 64 letters, digits, '_' or '-'; make one with: echo knura-$(openssl rand -hex 10)");
        }
        return new Secret(connectorId, trimmed.getBytes(StandardCharsets.US_ASCII));
    }

    /** Reads an access token from the secrets file. */
    static Secret parseToken(String connectorId, String text) {
        String trimmed = text.trim();
        if (!TOKEN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("the ntfy access token for " + connectorId
                    + " must look like tk_ followed by letters and digits, as ntfy shows it");
        }
        return new Secret(connectorId, trimmed.getBytes(StandardCharsets.US_ASCII));
    }

    /** Reads {@code ntfy.<id>.tags}: up to five emoji short names, separated by commas. */
    static List<String> parseTags(String connectorId, String text) {
        List<String> tags = new ArrayList<>();
        for (String part : text.split(",")) {
            String tag = part.trim().toLowerCase(Locale.ROOT);
            if (tag.isEmpty()) {
                continue;
            }
            if (!TAG.matcher(tag).matches()) {
                throw new IllegalArgumentException("ntfy." + connectorId + ".tags: \"" + tag
                        + "\" isn't an ntfy tag; use emoji short names like dog or seedling, separated by commas");
            }
            tags.add(tag);
        }
        if (tags.size() > MAX_TAGS) {
            throw new IllegalArgumentException("ntfy." + connectorId + ".tags: use at most " + MAX_TAGS + " tags");
        }
        return List.copyOf(tags);
    }

    static void checkLook(String id, Look look) {
        checkTemplate("ntfy." + id + ".title", look.title(), MAX_TITLE);
        checkTemplate("ntfy." + id + ".message", look.message(), MAX_MESSAGE);
        if (!PRIORITIES.containsKey(look.priority())) {
            throw new IllegalArgumentException("ntfy." + id + ".priority must be min, low, default, high or urgent");
        }
    }

    private static void checkTemplate(String key, String template, int max) {
        if (template.isBlank()) {
            throw new IllegalArgumentException(key + " is empty");
        }
        if (template.length() > max) {
            throw new IllegalArgumentException(key + " is longer than " + max + " characters");
        }
        Matcher m = PLACEHOLDER.matcher(template);
        while (m.find()) {
            if (!PLACEHOLDERS.contains(m.group(1))) {
                throw new IllegalArgumentException(key + ": " + m.group()
                        + " isn't something Knura can fill in; use {name}, {knot}, {time} or {phone}");
            }
        }
    }

    static void checkUrl(String id, URI url) {
        String key = "ntfy." + id + ".url";
        String scheme = url.getScheme() == null ? "" : url.getScheme().toLowerCase(Locale.ROOT);
        String host = url.getHost();
        if (host == null || !(scheme.equals("https") || scheme.equals("http"))) {
            throw new IllegalArgumentException(key + " must be an http:// or https:// address, like https://ntfy.sh");
        }
        String path = url.getRawPath() == null ? "" : url.getRawPath();
        if (!(path.isEmpty() || path.equals("/")) || url.getRawQuery() != null || url.getRawFragment() != null
                || url.getRawUserInfo() != null) {
            throw new IllegalArgumentException(key + " is the ntfy server's address, like https://ntfy.sh, with nothing"
                    + " after it: the topic and any token go in the secrets file");
        }
        if (scheme.equals("http") && !WebhookConnector.isLocal(host)) {
            throw new IllegalArgumentException(key + " must use https://, except for localhost or a private network"
                    + " address written as numbers, such as 192.168.1.20");
        }
    }

    private static boolean isThisComputer(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("localhost") || h.startsWith("127.") || h.equals("[::1]") || h.equals("::1");
    }
}
