package io.knura.knurd;

import io.knura.core.admin.PrivateFiles;
import io.knura.core.admin.PropertiesText;
import io.knura.core.backup.BackupFile;
import io.knura.core.backup.BackupRecord;
import io.knura.core.backup.SettingsFolder;
import io.knura.core.backup.SheetPage;
import io.knura.core.resolver.OwnerKey;
import io.knura.knurgn.Tapper;
import io.knura.core.resolver.ResolverClient;
import io.knura.knurgn.Knurgn;
import io.knura.knurgn.KnurgnConfig;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * The settings the setup page may change, kept in the same files people edit by hand, so the
 * page and a text editor always agree:
 *
 * <ul>
 *   <li>{@code knura.name} in {@code knurd.properties}: what this Knura is called.
 *   <li>{@code knurd-tags.properties}: each tag's label and icon ({@code <UID>.label}, {@code
 *       <UID>.icon}). Labels are free text, unlike knurgN's knot names.
 *   <li>The knurgN actions file ({@code actions.file}, made as {@code knurgn.properties} the first
 *       time it is needed) and its owner-only secrets file: connectors and which tags use them.
 * </ul>
 *
 * <p>Every change to the actions files is checked by loading them as knurd would at start-up; if
 * that fails the files are put back as they were and the error is returned, so the page can never
 * leave knurd with a config it won't start with. A good change is put into use straight away
 * through {@link LiveActions}.
 */
final class HomeSettings {
    static final String LABELS_FILE = "knurd-tags.properties";
    static final String DEFAULT_ACTIONS_FILE = "knurgn.properties";
    static final String DEFAULT_SECRETS_FILE = "knurgn-secrets.properties";
    static final Set<String> TYPES = Set.of("webhook", "homeassistant", "matter", "ntfy");
    /** How an ntfy alert looks: kept in the actions file as {@code ntfy.<id>.<key>}. */
    static final List<String> NTFY_LOOK = List.of("title", "message", "priority", "tags");
    static final String NTFY_DEFAULT_SERVER = "https://ntfy.sh";
    private static final String TOPIC_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    static final int MAX_LABEL = 40;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Pattern UID = Pattern.compile("[0-9A-F]{14}");
    private static final Pattern ICON = Pattern.compile("[a-z0-9-]{1,24}");

    /**
     * A tag's label and icon; either may be null. {@code named} is when the label last changed, in
     * milliseconds, or 0 when that isn't known (a label from before knurd kept the time).
     */
    record Label(String label, String icon, long named) {
        Label(String label, String icon) {
            this(label, icon, 0);
        }
    }

    /** The name that stands after {@link #syncName}, and when it was set. */
    record Named(String name, long changedAt) {}

    /**
     * A connector, without its secret. {@code extra} is only for ntfy: its look settings and
     * {@code token=saved} when an access token is kept (the token itself never leaves the file).
     */
    record Connection(String type, String id, String url, List<String> usedBy, Map<String, String> extra) {
        Connection(String type, String id, String url, List<String> usedBy) {
            this(type, id, url, usedBy, Map.of());
        }
    }

    private final Path knurdFile;
    private final Path dir;
    private final LiveActions live;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private Path actionsFile;
    private volatile Map<String, Label> labels;
    private volatile Map<String, String> who = Map.of();

    /**
     * @param actionsFile knurgN's file from {@code actions.file}, or null when it isn't set yet
     */
    HomeSettings(Path knurdFile, Path actionsFile, LiveActions live, Clock clock) throws IOException {
        this.knurdFile = knurdFile.toAbsolutePath();
        this.dir = this.knurdFile.getParent();
        this.actionsFile = actionsFile;
        this.live = live;
        this.clock = clock;
        this.labels = readLabels();
        live.labels(this::labelOf);
    }

    /** The tag's label, for tap events; fast, as it runs on every tap. */
    String labelOf(String uid) {
        Label l = labels.get(uid);
        return l == null ? null : l.label();
    }

    // ---- name ----

    synchronized String name() throws IOException {
        String name = load(knurdFile).getProperty("knura.name");
        return name == null || name.isBlank() ? null : name.trim();
    }

    synchronized void setName(String name) throws IOException {
        String problem = textProblem(name, MAX_LABEL);
        if (problem != null) {
            throw new IllegalArgumentException("name: " + problem);
        }
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), "knura.name", name.trim()));
    }

    // ---- the settings folder and the log ----

    /** The code checkout the settings folder is inside, or null; see {@link SettingsFolder#codeClone}. */
    Path codeClone() {
        return SettingsFolder.codeClone(dir);
    }

    /** log.level and log.file as saved now (the environment's KNURA_LOG_LEVEL still wins at start-up). */
    synchronized io.knura.core.log.Logs.Settings logSettings() throws IOException {
        Properties p = load(knurdFile);
        java.util.logging.Level level = io.knura.core.log.Logs.level(p.getProperty(io.knura.core.log.Logs.LEVEL_SETTING, "info"));
        String file = p.getProperty(io.knura.core.log.Logs.FILE_SETTING, "").trim();
        return new io.knura.core.log.Logs.Settings(level == null ? java.util.logging.Level.INFO : level,
                file.isEmpty() ? null : dir.resolve(file));
    }

    /** Saves log.level and uses it at once. */
    synchronized void setLogLevel(String name) throws IOException {
        java.util.logging.Level level = io.knura.core.log.Logs.level(name);
        if (level == null || !Set.of("error", "warn", "info", "debug").contains(name.trim())) {
            throw new IllegalArgumentException("logLevel: use error, warn, info or debug");
        }
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), io.knura.core.log.Logs.LEVEL_SETTING, name.trim()));
        io.knura.core.log.Logs.setLevel(level);
    }

    // ---- security and health alerts ----

    private volatile Alerts alerts;

    /** Puts the saved alert settings into use in {@code a}, and keeps it up to date with changes. */
    void alertsTo(Alerts a) throws IOException {
        this.alerts = a;
        a.use(alertSettings());
    }

    /** {@code alerts.connector} and {@code alerts.events} as saved now. */
    synchronized Alerts.Settings alertSettings() throws IOException {
        return Alerts.Settings.from(load(knurdFile));
    }

    /**
     * Saves where knurd's security and health alerts go and which events send one, and uses them at
     * once. {@code connector} is an ntfy connector's name, or empty to turn alerts off; either
     * argument may be null to leave it as it is.
     */
    synchronized Alerts.Settings setAlerts(String connector, String events) throws IOException {
        Alerts.Settings now = alertSettings();
        String text = read(knurdFile);
        if (connector != null) {
            String c = connector.trim();
            if (!c.isEmpty() && connections().stream().noneMatch(x -> x.type().equals("ntfy") && x.id().equals(c))) {
                throw new IllegalArgumentException("alertsConnector: add a phone alert (ntfy) named " + c + " first");
            }
            text = c.isEmpty() ? PropertiesText.remove(text, Alerts.CONNECTOR_SETTING)
                    : PropertiesText.set(text, Alerts.CONNECTOR_SETTING, c);
        }
        if (events != null) {
            Alerts.Settings parsed = new Alerts.Settings(now.connector(), Alerts.Settings.events(events));
            text = PropertiesText.set(text, Alerts.EVENTS_SETTING, parsed.eventsText());
        }
        rewrite(knurdFile, text);
        Alerts.Settings next = alertSettings();
        Alerts a = alerts;
        if (a != null) {
            a.use(next);
        }
        return next;
    }

    /** Sends a made-up alert through {@code connector} now, for "Send a test alert". */
    io.knura.knurgn.Delivery testAlert(String connector) {
        Alerts a = alerts;
        if (a == null) {
            throw new NotFound("alerts aren't set up in this knurd");
        }
        return a.test(connector);
    }

    // ---- the address phones use ----

    /** public.url as saved now; knurd itself keeps using the one it started with until a restart. */
    synchronized String publicUrl() throws IOException {
        return KnurdConfig.publicUrl(load(knurdFile).getProperty("public.url", "").trim());
    }

    synchronized void setPublicUrl(String url) throws IOException {
        String clean = KnurdConfig.publicUrl(url == null ? "" : url.trim());
        if (clean == null) {
            throw new IllegalArgumentException("publicUrl is missing");
        }
        if (clean.length() > 200) {
            throw new IllegalArgumentException("publicUrl is too long");
        }
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), "public.url", clean));
    }

    // ---- who can use each tag ----

    /** Anyone may use the tag: what every tag does unless its owner changes it. */
    static final String ANYONE = "anyone";
    /** Any phone paired with this knurd, signing its taps. */
    static final String PHONES = "phones";
    private static final int MAX_PHONES = 20;

    /**
     * Who may use the tag {@code uid}: {@link #ANYONE}, {@link #PHONES}, or the names of the paired
     * phones that may, comma-separated.
     */
    String who(String uid) {
        String w = who.get(uid);
        return w == null ? ANYONE : w;
    }

    /**
     * Whether a tap of {@code uid} may run its actions. {@code tapper} is the paired phone that signed
     * the tap, or null for a tap from a plain browser.
     */
    boolean allows(String uid, Tapper tapper) {
        String w = who(uid);
        if (w.equals(ANYONE)) {
            return true;
        }
        if (tapper == null) {
            return false;
        }
        return w.equals(PHONES) || split(w).contains(tapper.phone());
    }

    /** Changes who may use {@code uid}; see {@link #who}. */
    synchronized String setWho(String uid, String value) throws IOException {
        uid = uid(uid);
        String clean = cleanWho(value);
        Path file = dir.resolve(LABELS_FILE);
        String text = Files.exists(file) ? read(file) : "# Tag labels and icons, set on the setup page or in the Knura app.\n";
        text = clean.equals(ANYONE) ? PropertiesText.remove(text, uid + ".who") : PropertiesText.set(text, uid + ".who", clean);
        Files.writeString(file, text, StandardCharsets.UTF_8);
        labels = readLabels();
        return clean;
    }

    static String cleanWho(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty() || v.equals(ANYONE)) {
            return ANYONE;
        }
        if (v.equals(PHONES)) {
            return PHONES;
        }
        List<String> names = split(v);
        if (names.isEmpty() || names.size() > MAX_PHONES
                || !names.stream().allMatch(io.knura.core.admin.AdminTokens::isValidName)) {
            throw new IllegalArgumentException("who: anyone, phones, or up to " + MAX_PHONES + " phone names, comma-separated");
        }
        return String.join(",", new TreeSet<>(names));
    }

    // ---- tag labels ----

    Map<String, Label> labels() {
        return labels;
    }

    synchronized void setLabel(String uid, String label, String icon) throws IOException {
        uid = uid(uid);
        if (label != null && textProblem(label, MAX_LABEL) != null) {
            throw new IllegalArgumentException("label: " + textProblem(label, MAX_LABEL));
        }
        if (icon != null && !ICON.matcher(icon).matches()) {
            throw new IllegalArgumentException("icon: use 1 to 24 lowercase letters, digits or '-'");
        }
        Label before = labels.get(uid);
        String clean = label == null ? null : label.trim();
        boolean renamed = !java.util.Objects.equals(clean, before == null ? null : before.label());
        writeLabel(uid, clean, icon, renamed ? clock.millis() : (before == null ? 0 : before.named()));
    }

    /**
     * A rename from the Knura app, made at {@code changedAt} (milliseconds; a time in the future
     * counts as now). The newest change wins, the same rule a hosted account uses: it is kept only
     * if the tag wasn't renamed after that time here, on the dashboard or by another phone. A name
     * from before knurd kept the time counts as time 0, so the app's names from before sharing
     * (sent at time 0) only fill in tags that have no name. An empty name takes the name off.
     *
     * @return the name that stands, which the app then shows
     */
    synchronized Named syncName(String uid, String name, long changedAt) throws IOException {
        uid = uid(uid);
        String clean = name == null ? "" : name.trim();
        if (!clean.isEmpty() && textProblem(clean, MAX_LABEL) != null) {
            throw new IllegalArgumentException("name: " + textProblem(clean, MAX_LABEL));
        }
        long at = Math.max(0, Math.min(changedAt, clock.millis()));
        Label before = labels.get(uid);
        // No name and no time yet: anything fills it in, even a name sent at time 0.
        long standing = before == null || before.label() == null && before.named() == 0 ? -1 : before.named();
        if (at > standing) {
            writeLabel(uid, clean.isEmpty() ? null : clean, before == null ? null : before.icon(), at);
            before = labels.get(uid);
        }
        return before == null ? new Named(null, 0) : new Named(before.label(), before.named());
    }

    private void writeLabel(String uid, String label, String icon, long named) throws IOException {
        Path file = dir.resolve(LABELS_FILE);
        String text = Files.exists(file) ? read(file) : "# Tag labels and icons, set on the setup page or in the Knura app.\n";
        text = label == null ? PropertiesText.remove(text, uid + ".label") : PropertiesText.set(text, uid + ".label", label);
        text = icon == null ? PropertiesText.remove(text, uid + ".icon") : PropertiesText.set(text, uid + ".icon", icon);
        text = named <= 0 ? PropertiesText.remove(text, uid + ".named") : PropertiesText.set(text, uid + ".named", Long.toString(named));
        Files.writeString(file, text, StandardCharsets.UTF_8);
        labels = readLabels();
    }

    private Map<String, Label> readLabels() throws IOException {
        Path file = dir.resolve(LABELS_FILE);
        if (!Files.exists(file)) {
            return Map.of();
        }
        Properties p = load(file);
        Map<String, String> access = new TreeMap<>();
        for (String key : p.stringPropertyNames()) {
            if (key.length() == 18 && key.endsWith(".who") && UID.matcher(key.substring(0, 14).toUpperCase(Locale.ROOT)).matches()) {
                try {
                    access.put(key.substring(0, 14).toUpperCase(Locale.ROOT), cleanWho(p.getProperty(key)));
                } catch (IllegalArgumentException e) {
                    // A broken line keeps the tag closed to browsers rather than open to anyone.
                    access.put(key.substring(0, 14).toUpperCase(Locale.ROOT), PHONES);
                }
            }
        }
        who = Map.copyOf(access);
        Map<String, Label> out = new TreeMap<>();
        for (String key : p.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (dot != 14 || !UID.matcher(key.substring(0, dot).toUpperCase(Locale.ROOT)).matches()) {
                continue;
            }
            String u = key.substring(0, dot).toUpperCase(Locale.ROOT);
            out.computeIfAbsent(u, k -> new Label(clean(p.getProperty(k + ".label")), clean(p.getProperty(k + ".icon")),
                    millis(p.getProperty(k + ".named"))));
        }
        return Map.copyOf(out);
    }

    private static long millis(String text) {
        try {
            return text == null ? 0 : Math.max(0, Long.parseLong(text.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---- actions ----

    /** Which connectors each tag runs, by UID. */
    synchronized Map<String, List<String>> tagActions() throws IOException {
        Map<String, List<String>> out = new TreeMap<>();
        if (actionsFile == null || !Files.exists(actionsFile)) {
            return out;
        }
        Properties rules = load(actionsFile);
        for (String key : rules.stringPropertyNames()) {
            String[] parts = key.split("\\.");
            if (parts.length == 3 && parts[0].equals("knot") && parts[2].equals("actions")) {
                out.put(parts[1].toUpperCase(Locale.ROOT), split(rules.getProperty(key)));
            }
        }
        return out;
    }

    synchronized List<Connection> connections() throws IOException {
        List<Connection> out = new ArrayList<>();
        if (actionsFile == null || !Files.exists(actionsFile)) {
            return out;
        }
        Properties rules = load(actionsFile);
        Map<String, List<String>> uses = tagActions();
        Properties secrets = null;
        for (String key : new TreeSet<>(rules.stringPropertyNames())) {
            String[] parts = key.split("\\.");
            if (parts.length == 3 && TYPES.contains(parts[0]) && parts[2].equals("url")) {
                List<String> by = new ArrayList<>();
                uses.forEach((uid, ids) -> {
                    if (ids.contains(parts[1])) {
                        by.add(uid);
                    }
                });
                Map<String, String> extra = new java.util.LinkedHashMap<>();
                if (parts[0].equals("ntfy")) {
                    for (String look : NTFY_LOOK) {
                        String v = rules.getProperty("ntfy." + parts[1] + "." + look);
                        if (v != null) {
                            extra.put(look, v.trim());
                        }
                    }
                    if (secrets == null) {
                        secrets = loadSecrets(rules);
                    }
                    if (secrets.getProperty(parts[1] + ".token") != null) {
                        extra.put("token", "saved");
                    }
                }
                out.add(new Connection(parts[0], parts[1], rules.getProperty(key).trim(), by, Map.copyOf(extra)));
            }
        }
        return out;
    }

    /**
     * Gives a connector a fresh secret (a new Home Assistant webhook id, ntfy topic or signing secret), for when
     * the old one is lost. The old one stops working at once. Returns the new one, shown only now.
     */
    synchronized String newConnectionSecret(String type, String id) throws IOException {
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("type must be webhook, homeassistant, matter or ntfy");
        }
        id(id);
        if (actionsFile == null || !Files.exists(actionsFile)
                || load(actionsFile).getProperty(type + "." + id + ".url") == null) {
            throw new NotFound("no " + type + " connector named " + id);
        }
        Properties rules = load(actionsFile);
        Path secretsFile = secretsFile(rules);
        String secrets = Files.exists(secretsFile) ? read(secretsFile) : "";
        String secret = newSecret(type);
        change(read(actionsFile), secretsFile, PropertiesText.set(secrets, id, secret));
        return secret;
    }

    /**
     * Adds a connector or changes its address. A new one gets a fresh secret (a whsec_ signing
     * secret, or a Home Assistant webhook id, or an
     * ntfy topic), returned here once and never again; changing the
     * address of an existing one keeps its secret, and returns empty.
     */
    synchronized Optional<String> putConnection(String type, String id, String url) throws IOException {
        return putConnection(type, id, url, Map.of());
    }

    /**
     * Adds or changes a connector, as {@link #putConnection(String, String, String)}. For ntfy,
     * {@code extra} may hold {@code topic} (the "secret": made at random when a new connector has
     * none), {@code token} (an access token; empty takes it away), and the look settings in
     * {@link #NTFY_LOOK} (empty goes back to the default). Keys left out stay as they are. Returns
     * the topic when it is new or changed, since that is the only time the page can show it.
     */
    synchronized Optional<String> putConnection(String type, String id, String url, Map<String, String> extra)
            throws IOException {
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("type must be webhook, homeassistant, matter or ntfy");
        }
        id(id);
        boolean ntfy = type.equals("ntfy");
        if (ntfy && (url == null || url.isBlank())) {
            url = NTFY_DEFAULT_SERVER;
        }
        if (url == null || url.isBlank() || url.length() > 2048) {
            throw new IllegalArgumentException("url: give the address to send to");
        }
        for (String key : extra.keySet()) {
            if (!ntfy || !(key.equals("topic") || key.equals("token") || NTFY_LOOK.contains(key))) {
                throw new IllegalArgumentException(key + ": only ntfy connectors have that setting");
            }
        }
        ensureActionsFile();
        Properties rules = load(actionsFile);
        for (String other : TYPES) {
            if (!other.equals(type) && rules.getProperty(other + "." + id + ".url") != null) {
                throw new IllegalArgumentException("there is already a " + other + " connector named " + id);
            }
        }
        Path secretsFile = secretsFile(rules);
        String secrets = Files.exists(secretsFile) ? read(secretsFile) : "";
        Properties secretProps = new Properties();
        secretProps.load(new StringReader(secrets));
        String secret = null;
        String topic = extra.get("topic");
        if (topic != null && !topic.isBlank()) {
            secret = topic.trim();
            secrets = PropertiesText.set(secrets, id, secret);
        } else if (secretProps.getProperty(id) == null) {
            secret = newSecret(type);
            secrets = PropertiesText.set(secrets, id, secret);
        }
        String token = extra.get("token");
        if (token != null) {
            secrets = token.isBlank() ? PropertiesText.remove(secrets, id + ".token")
                    : PropertiesText.set(secrets, id + ".token", token.trim());
        }
        String rulesText = PropertiesText.set(read(actionsFile), type + "." + id + ".url", url.trim());
        for (String look : NTFY_LOOK) {
            String v = extra.get(look);
            if (v != null) {
                String key = "ntfy." + id + "." + look;
                rulesText = v.isBlank() ? PropertiesText.remove(rulesText, key) : PropertiesText.set(rulesText, key, v.trim());
            }
        }
        change(rulesText, secretsFile, secrets);
        return Optional.ofNullable(secret);
    }

    /** Removes a connector and its secret. Refused while a tag still uses it. */
    synchronized void removeConnection(String type, String id) throws IOException {
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("type must be webhook, homeassistant, matter or ntfy");
        }
        id(id);
        if (actionsFile == null || !Files.exists(actionsFile) || load(actionsFile).getProperty(type + "." + id + ".url") == null) {
            throw new NotFound("no " + type + " connector named " + id);
        }
        for (Map.Entry<String, List<String>> e : tagActions().entrySet()) {
            if (e.getValue().contains(id)) {
                throw new InUse("tag " + e.getKey() + " still uses " + id + "; take it off that tag first");
            }
        }
        if (id.equals(alertSettings().connector())) {
            throw new InUse("security alerts go to " + id + "; turn them off or pick another in Settings first");
        }
        Properties rules = load(actionsFile);
        Path secretsFile = secretsFile(rules);
        String secrets = Files.exists(secretsFile)
                ? PropertiesText.remove(PropertiesText.remove(read(secretsFile), id), id + ".token") : "";
        String rulesText = PropertiesText.remove(read(actionsFile), type + "." + id + ".url");
        if (type.equals("ntfy")) {
            for (String look : NTFY_LOOK) {
                rulesText = PropertiesText.remove(rulesText, "ntfy." + id + "." + look);
            }
        }
        change(rulesText, secretsFile, secrets);
    }

    /** Sets which connectors a tag runs, in order. An empty list takes the tag's rule away. */
    synchronized void setTagActions(String uid, List<String> ids) throws IOException {
        uid = uid(uid);
        for (String id : ids) {
            id(id);
        }
        if (ids.isEmpty() && (actionsFile == null || !Files.exists(actionsFile))) {
            return;
        }
        ensureActionsFile();
        Properties rules = load(actionsFile);
        Path secretsFile = secretsFile(rules);
        String text = read(actionsFile);
        if (ids.isEmpty()) {
            text = PropertiesText.remove(PropertiesText.remove(text, "knot." + uid + ".actions"), "knot." + uid + ".name");
        } else {
            text = PropertiesText.set(text, "knot." + uid + ".actions", String.join(",", ids));
        }
        change(text, secretsFile, Files.exists(secretsFile) ? read(secretsFile) : null);
    }

    /** Reads the actions files again after someone edited them by hand. */
    synchronized int reload() throws IOException {
        if (actionsFile == null) {
            return 0;
        }
        if (!Files.exists(actionsFile)) {
            throw new IllegalArgumentException("the actions file " + actionsFile.getFileName() + " is missing");
        }
        Knurgn next = KnurgnConfig.load(actionsFile, clock);
        live.replace(next);
        return next.knotCount();
    }

    /** Runs a tag's actions now, as "Send a test" on the setup page; the number started. */
    int test(String uid) {
        return live.test(uid(uid));
    }

    int knotCount() {
        return live.knotCount();
    }

    /**
     * Sends one test event to a connector and waits for its answer, for the dashboard's "Send a
     * test". The event names the first tag that uses the connector, or a made-up all-zero UID.
     */
    io.knura.knurgn.Delivery testConnection(String type, String id) throws IOException {
        Connection c = connections().stream().filter(x -> x.type().equals(type) && x.id().equals(id)).findFirst()
                .orElseThrow(() -> new NotFound("no " + type + " connector named " + id));
        String uid = c.usedBy().isEmpty() ? "00000000000000" : c.usedBy().get(0);
        io.knura.knurgn.Delivery d = live.tryConnector(id, uid);
        if (d == null) {
            throw new NotFound("knurd hasn't loaded " + id + " yet; reload the actions");
        }
        return d;
    }

    /** How each connector's latest action ended. */
    Map<String, LiveActions.Last> lastResults() {
        return live.last();
    }


    // ---- backups ----

    /**
     * A passphrase-locked backup of the settings folder (as {@code knurctl backup create} makes),
     * recorded as this master key's latest backup file.
     */
    synchronized byte[] backupFile(char[] passphrase) throws IOException {
        if (passphrase.length < BackupFile.MIN_PASSPHRASE) {
            throw new IllegalArgumentException("passphrase: use at least " + BackupFile.MIN_PASSPHRASE + " characters");
        }
        byte[] master = masterKey();
        SettingsFolder.Collected collected = SettingsFolder.collect(dir);
        java.time.Instant now = clock.instant();
        byte[] sealed;
        try {
            sealed = BackupFile.seal(collected.files(), now, passphrase, random);
        } finally {
            collected.files().values().forEach(b -> java.util.Arrays.fill(b, (byte) 0));
        }
        BackupRecord.record(dir, BackupRecord.keyId(master), BackupRecord.Kind.FILE, now);
        java.util.Arrays.fill(master, (byte) 0);
        return sealed;
    }

    /** The printable recovery sheet (as {@code knurctl backup sheet} makes), recorded as made. */
    synchronized String recoverySheet() throws IOException {
        Properties p = load(knurdFile);
        byte[] master = masterKey();
        String id = BackupRecord.keyId(master);
        String owner = p.getProperty("resolver.owner", "").trim();
        byte[] seed = null;
        if (!owner.isEmpty() && !p.getProperty("resolver.key", "").isBlank()) {
            seed = io.knura.core.crypto.Hex.decode(OwnerKey.load(p.getProperty("resolver.key").trim(),
                    p.getProperty("resolver.publicKey", "").trim()).seedHex());
        }
        java.time.Instant now = clock.instant();
        String html = SheetPage.render(id, now.atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString(), master,
                owner.isEmpty() ? null : owner, p.getProperty("resolver.url", ResolverClient.DEFAULT_URL).trim(), seed);
        java.util.Arrays.fill(master, (byte) 0);
        if (seed != null) {
            java.util.Arrays.fill(seed, (byte) 0);
        }
        BackupRecord.record(dir, id, BackupRecord.Kind.SHEET, now);
        return html;
    }

    private byte[] masterKey() throws IOException {
        byte[] master = KnurdConfig.masterKey(load(knurdFile), dir);
        if (master == null) {
            throw new IllegalArgumentException("this knurd has no master.key, so there is no key to back up");
        }
        return master;
    }

    /** The phones allowed to set tags up: the names in admin.provision.tokens. */
    synchronized List<String> phones() throws IOException {
        return split(load(knurdFile).getProperty("admin.provision.tokens"));
    }

    /** Adds a phone to admin.provision.tokens, so it may set tags up after a restart too. */
    synchronized void addPhone(String name) throws IOException {
        List<String> names = new java.util.ArrayList<>(split(load(knurdFile).getProperty("admin.provision.tokens")));
        if (!names.contains(name)) {
            names.add(name);
            java.util.Collections.sort(names);
            rewrite(knurdFile, PropertiesText.set(read(knurdFile), "admin.provision.tokens", String.join(",", names)));
        }
    }

    /** Takes a phone off admin.provision.tokens; whether it was there. */
    synchronized boolean removePhone(String name) throws IOException {
        List<String> names = new java.util.ArrayList<>(split(load(knurdFile).getProperty("admin.provision.tokens")));
        if (!names.remove(name)) {
            return false;
        }
        String text = read(knurdFile);
        rewrite(knurdFile, names.isEmpty() ? PropertiesText.remove(text, "admin.provision.tokens")
                : PropertiesText.set(text, "admin.provision.tokens", String.join(",", names)));
        return true;
    }

    /** admin.tls.keystore as saved, resolved against the settings folder, or null. */
    synchronized Path adminKeystore() throws IOException {
        String k = load(knurdFile).getProperty("admin.tls.keystore", "").trim();
        return k.isEmpty() ? null : dir.resolve(k);
    }

    /** admin.tls.password.file as saved, resolved against the settings folder, or null. */
    synchronized Path adminKeystorePassword() throws IOException {
        String k = load(knurdFile).getProperty("admin.tls.password.file", "").trim();
        return k.isEmpty() ? null : dir.resolve(k);
    }

    /** Saves the admin TLS key's files (names in the settings folder). */
    synchronized void setAdminKeystore(String keystore, String passwordFile) throws IOException {
        String text = PropertiesText.set(read(knurdFile), "admin.tls.keystore", keystore);
        rewrite(knurdFile, PropertiesText.set(text, "admin.tls.password.file", passwordFile));
    }

    /** Saves admin.lan.port, the Wi-Fi listener's port. */
    synchronized void setLanPort(int port) throws IOException {
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), "admin.lan.port", String.valueOf(port)));
    }

    /**
     * Whether browsers on the home network may open the dashboard through the Wi-Fi listener
     * (admin.lan.browser). Unset means yes: before this switch existed they always could, and a
     * computer set up with {@code --lan} needs it for its first password.
     */
    synchronized boolean browserOnWifi() throws IOException {
        return !"false".equalsIgnoreCase(load(knurdFile).getProperty("admin.lan.browser", "").trim());
    }

    /** Saves admin.lan.browser. */
    synchronized void setBrowserOnWifi(boolean on) throws IOException {
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), "admin.lan.browser", String.valueOf(on)));
    }

    /** The settings folder. */
    Path folder() {
        return dir;
    }

    // ---- helpers ----

    /** The first change through the setup page makes knurgn.properties and points knurd at it. */
    private void ensureActionsFile() throws IOException {
        if (actionsFile != null) {
            if (!Files.exists(actionsFile)) {
                Files.writeString(actionsFile, "secrets.file=" + DEFAULT_SECRETS_FILE + "\n", StandardCharsets.UTF_8);
            }
            return;
        }
        Path file = dir.resolve(DEFAULT_ACTIONS_FILE);
        if (!Files.exists(file)) {
            Files.writeString(file, "# What each tag does. The setup page changes this file; you may edit it too.\n"
                    + "secrets.file=" + DEFAULT_SECRETS_FILE + "\n", StandardCharsets.UTF_8);
        }
        rewrite(knurdFile, PropertiesText.set(read(knurdFile), "actions.file", DEFAULT_ACTIONS_FILE));
        actionsFile = file;
    }

    /**
     * Writes the actions file and secrets file, then loads them as knurd would. If that fails,
     * puts both back and throws, so a bad change never sticks.
     *
     * @param secrets the secrets file's new text, or null to leave it alone
     */
    private void change(String rulesText, Path secretsFile, String secrets) throws IOException {
        String oldRules = read(actionsFile);
        String oldSecrets = Files.exists(secretsFile) ? read(secretsFile) : null;
        Files.writeString(actionsFile, rulesText, StandardCharsets.UTF_8);
        if (secrets != null) {
            PrivateFiles.replace(secretsFile, secrets);
        }
        Knurgn next;
        try {
            next = KnurgnConfig.load(actionsFile, clock);
        } catch (IllegalArgumentException | IOException e) {
            Files.writeString(actionsFile, oldRules, StandardCharsets.UTF_8);
            if (secrets != null) {
                if (oldSecrets == null) {
                    Files.deleteIfExists(secretsFile);
                } else {
                    PrivateFiles.replace(secretsFile, oldSecrets);
                }
            }
            throw e;
        }
        live.replace(next);
    }

    private Path secretsFile(Properties rules) {
        return actionsFile.toAbsolutePath().getParent()
                .resolve(rules.getProperty("secrets.file", DEFAULT_SECRETS_FILE).trim());
    }

    private Properties loadSecrets(Properties rules) throws IOException {
        Path file = secretsFile(rules);
        return Files.exists(file) ? load(file) : new Properties();
    }

    private String newSecret(String type) {
        if (type.equals("ntfy")) {
            // A topic is like a password on a public ntfy server: 20 random characters is about 103 bits.
            StringBuilder topic = new StringBuilder("knura-");
            for (int i = 0; i < 20; i++) {
                topic.append(TOPIC_CHARS.charAt(random.nextInt(TOPIC_CHARS.length())));
            }
            return topic.toString();
        }
        if (type.equals("homeassistant")) {
            byte[] b = new byte[36];
            random.nextBytes(b);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(b); // 48 characters
        }
        byte[] b = new byte[32];
        random.nextBytes(b);
        return "whsec_" + Base64.getEncoder().encodeToString(b);
    }

    /** knurd.properties holds the master key, so it stays owner-only. */
    private static void rewrite(Path file, String text) throws IOException {
        PrivateFiles.replace(file, text);
    }

    static String uid(String uid) {
        String u = uid == null ? "" : uid.toUpperCase(Locale.ROOT);
        if (!UID.matcher(u).matches()) {
            throw new NotFound("a tag UID is 14 hex digits, like 042D6B02936980");
        }
        return u;
    }

    static String id(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("a connector name uses 1 to 64 letters, digits, '.', '_' or '-'");
        }
        return id;
    }

    /** Why some free text can't be used as a name or label, or null. */
    static String textProblem(String s, int max) {
        if (s == null || s.isBlank()) {
            return "it can't be empty";
        }
        if (s.trim().length() > max) {
            return "use at most " + max + " characters";
        }
        if (s.chars().anyMatch(Character::isISOControl)) {
            return "it can't have line breaks or control characters";
        }
        return null;
    }

    static List<String> split(String list) {
        List<String> out = new ArrayList<>();
        if (list == null) {
            return out;
        }
        for (String s : list.split(",")) {
            if (!s.isBlank() && !out.contains(s.trim())) {
                out.add(s.trim());
            }
        }
        return out;
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static Properties load(Path file) throws IOException {
        Properties p = new Properties();
        p.load(new StringReader(read(file)));
        return p;
    }

    /** A tag or connector that doesn't exist: 404. */
    static final class NotFound extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        NotFound(String message) {
            super(message);
        }
    }

    /** A connector a tag still uses: 409. */
    static final class InUse extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        InUse(String message) {
            super(message);
        }
    }
}
