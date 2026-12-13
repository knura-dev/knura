package io.knura.link;

import io.knura.core.admin.PrivateFiles;
import io.knura.core.admin.PropertiesText;
import io.knura.knurgn.Delivery;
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
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * The home link's settings folder, as the setup page changes it: the pairing in {@code
 * link.properties} and its secrets file, and the connectors in {@code knurgn.properties} and
 * {@code knurgn-secrets.properties}. Each file keeps its comments and the lines the page doesn't
 * touch, so it can still be edited by hand. A change to the connectors is loaded the way
 * knura-link loads them at start-up; if that fails, the files are put back and nothing changes.
 */
final class LinkHome {
    static final Set<String> TYPES = Set.of("webhook", "homeassistant", "matter", "ntfy");
    private static final String TOPIC_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    static final String SECRETS_FILE = "knurgn-secrets.properties";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    /** What Home Assistant accepts as a webhook id, and knurgN's shortest. */
    private static final Pattern WEBHOOK_ID = Pattern.compile("[A-Za-z0-9_-]{32,128}");

    /** A connector: its kind, name and address. Its secret is never read back out. */
    record Connection(String type, String id, String url, List<String> usedBy) {}

    private final Path configFile;
    private final Clock clock;
    private final LiveEngine engine;
    private final SecureRandom random = new SecureRandom();

    LinkHome(Path configFile, Clock clock, LiveEngine engine) {
        this.configFile = configFile.toAbsolutePath();
        this.clock = clock;
        this.engine = engine;
    }

    Path folder() {
        return configFile.getParent();
    }

    Path configFile() {
        return configFile;
    }

    synchronized boolean paired() {
        return Files.exists(configFile);
    }

    synchronized LinkConfig config() throws IOException {
        return LinkConfig.load(configFile);
    }

    // ---- pairing ----

    /**
     * Pairs with a code from the dashboard. Pairing again keeps the other settings in {@code
     * link.properties} and only swaps the address, account and login. The code is checked first,
     * so a bad one changes nothing.
     */
    synchronized LinkConfig pair(String code) throws IOException {
        PairingCode pairing = PairingCode.parse(code);
        if (!Files.exists(configFile)) {
            Path secrets = folder().resolve(LinkConfig.DEFAULT_SECRETS_FILE);
            Files.deleteIfExists(secrets); // left behind by an unpair that didn't finish
            LinkConfig.save(configFile, pairing);
        } else {
            Path secrets = linkSecretsFile();
            String text = Files.exists(secrets) ? read(secrets) : "";
            PrivateFiles.replace(secrets, PropertiesText.set(text, "token", pairing.token()));
            String settings = PropertiesText.set(read(configFile), "url", pairing.url().toString());
            Files.writeString(configFile, PropertiesText.set(settings, "owner", pairing.owner()), StandardCharsets.UTF_8);
        }
        return LinkConfig.load(configFile);
    }

    /** Deletes this computer's login. The connectors stay, ready for the next pairing. */
    synchronized void unpair() throws IOException {
        if (!Files.exists(configFile)) {
            return;
        }
        Files.deleteIfExists(linkSecretsFile());
        Files.delete(configFile);
    }

    private Path linkSecretsFile() throws IOException {
        Properties p = load(configFile);
        return folder().resolve(p.getProperty("secrets.file", LinkConfig.DEFAULT_SECRETS_FILE).trim());
    }

    // ---- connectors ----

    /** The knurgN config: the one {@code link.properties} names, or knurgn.properties beside it. */
    synchronized Path actionsFile() throws IOException {
        if (Files.exists(configFile)) {
            String name = load(configFile).getProperty("actions.file", LinkConfig.DEFAULT_ACTIONS_FILE).trim();
            return folder().resolve(name);
        }
        return folder().resolve(LinkConfig.DEFAULT_ACTIONS_FILE);
    }

    /** Loads the connectors into the engine, as at start-up. A missing file is no connectors yet. */
    synchronized Knurgn load() throws IOException {
        Path actions = actionsFile();
        Knurgn next = Files.exists(actions) ? KnurgnConfig.load(actions, clock) : new Knurgn(List.of(), clock);
        engine.replace(next);
        return next;
    }

    synchronized List<Connection> connections() throws IOException {
        List<Connection> out = new ArrayList<>();
        Path actions = actionsFile();
        if (!Files.exists(actions)) {
            return out;
        }
        Properties rules = load(actions);
        for (String key : new TreeSet<>(rules.stringPropertyNames())) {
            String[] parts = key.split("\\.");
            if (parts.length == 3 && TYPES.contains(parts[0]) && parts[2].equals("url")) {
                out.add(new Connection(parts[0], parts[1], rules.getProperty(key).trim(), usedBy(rules, parts[1])));
            }
        }
        return out;
    }

    /** The tags whose rules in the knurgN file name {@code id}. */
    private static List<String> usedBy(Properties rules, String id) {
        List<String> uids = new ArrayList<>();
        for (String key : new TreeSet<>(rules.stringPropertyNames())) {
            String[] parts = key.split("\\.");
            if (parts.length == 3 && parts[0].equals("knot") && parts[2].equals("actions")) {
                for (String s : rules.getProperty(key).split(",")) {
                    if (s.trim().equals(id)) {
                        uids.add(parts[1].toUpperCase(Locale.ROOT));
                    }
                }
            }
        }
        return uids;
    }

    /**
     * Which connectors the dashboard may choose: {@code dashboard.connectors} in link.properties,
     * or all of them.
     */
    synchronized Set<String> offered() throws IOException {
        Set<String> all = engine.connectorIds();
        if (!Files.exists(configFile)) {
            return all;
        }
        String list = load(configFile).getProperty("dashboard.connectors");
        if (list == null || list.isBlank()) {
            return all;
        }
        Set<String> out = new TreeSet<>();
        if (!list.strip().equals("none")) {
            for (String s : list.split(",")) {
                if (all.contains(s.strip())) {
                    out.add(s.strip());
                }
            }
        }
        return out;
    }

    /**
     * Adds a connector, or changes the address of one. A new one needs a secret: for Home
     * Assistant, the webhook id from the automation ({@code secret}, or one made here when it's
     * null); for a webhook or the Matter bridge, a new {@code whsec_} signing secret is always made;
     * for an ntfy phone alert, a long random topic (subscribe to it in the ntfy app).
     * Returns the secret when a new one was saved, so the page can show it this once.
     */
    synchronized Optional<String> putConnection(String type, String id, String url, String secret) throws IOException {
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("pick Home Assistant, Matter bridge, webhook or phone alert");
        }
        id(id);
        if (type.equals("ntfy") && (url == null || url.isBlank())) {
            url = "https://ntfy.sh";
        }
        if (url == null || url.isBlank() || url.length() > 2048) {
            throw new IllegalArgumentException("give the address to send to");
        }
        if (secret != null && !secret.isBlank()) {
            if (!type.equals("homeassistant")) {
                throw new IllegalArgumentException("a signing secret is made for you");
            }
            if (!WEBHOOK_ID.matcher(secret.strip()).matches()) {
                throw new IllegalArgumentException("a Home Assistant webhook ID here is 32 to 128 letters, digits, '_' or '-'");
            }
        }
        Path actions = actionsFile();
        if (!Files.exists(actions)) {
            Files.createDirectories(actions.toAbsolutePath().getParent());
            Files.writeString(actions, "# What taps can do at home. knura-link's setup page changes this file; you may edit it too.\n"
                    + "secrets.file=" + SECRETS_FILE + "\n", StandardCharsets.UTF_8);
        }
        Properties rules = load(actions);
        for (String other : TYPES) {
            if (!other.equals(type) && rules.getProperty(other + "." + id + ".url") != null) {
                throw new IllegalArgumentException("there is already a connector named " + id);
            }
        }
        Path secretsFile = secretsFile(actions, rules);
        String secrets = Files.exists(secretsFile) ? read(secretsFile) : "";
        Properties secretProps = new Properties();
        secretProps.load(new StringReader(secrets));
        String saved = null;
        boolean isNew = rules.getProperty(type + "." + id + ".url") == null;
        if (secretProps.getProperty(id) == null || (secret != null && !secret.isBlank())) {
            saved = secret != null && !secret.isBlank() ? secret.strip() : newSecret(type);
            secrets = PropertiesText.set(secrets, id, saved);
        }
        String rulesText = PropertiesText.set(read(actions), type + "." + id + ".url", url.strip());
        change(actions, rulesText, secretsFile, secrets);
        if (isNew) {
            offerToo(id);
        }
        return Optional.ofNullable(saved);
    }

    /** Removes a connector and its secret. Refused while a tag rule in the knurgN file still uses it. */
    synchronized void removeConnection(String id) throws IOException {
        id(id);
        Connection c = connections().stream().filter(x -> x.id().equals(id)).findFirst()
                .orElseThrow(() -> new NotFound("there is no connector named " + id));
        if (!c.usedBy().isEmpty()) {
            throw new IllegalArgumentException("tag " + c.usedBy().get(0) + " uses " + id + " in "
                    + actionsFile().getFileName() + "; take it off that rule first");
        }
        Path actions = actionsFile();
        Properties rules = load(actions);
        Path secretsFile = secretsFile(actions, rules);
        String secrets = Files.exists(secretsFile)
                ? PropertiesText.remove(PropertiesText.remove(read(secretsFile), id), id + ".token") : null;
        String rulesText = PropertiesText.remove(read(actions), c.type() + "." + id + ".url");
        if (c.type().equals("ntfy")) {
            for (String look : List.of("title", "message", "priority", "tags")) {
                rulesText = PropertiesText.remove(rulesText, "ntfy." + id + "." + look);
            }
        }
        change(actions, rulesText, secretsFile, secrets);
        stopOffering(id);
    }

    /** Sends one test event to a connector and waits for its answer. */
    Delivery test(String id) throws IOException {
        Connection c = connections().stream().filter(x -> x.id().equals(id)).findFirst()
                .orElseThrow(() -> new NotFound("there is no connector named " + id));
        String uid = c.usedBy().isEmpty() ? "00000000000000" : c.usedBy().get(0);
        Delivery d = engine.tryConnector(id, uid);
        if (d == null) {
            throw new NotFound(id + " isn't loaded yet; restart knura-link");
        }
        return d;
    }

    /** If link.properties lists the dashboard's connectors, a new one joins the list. */
    private void offerToo(String id) throws IOException {
        if (!Files.exists(configFile)) {
            return;
        }
        String list = load(configFile).getProperty("dashboard.connectors");
        if (list == null || list.isBlank()) {
            return;
        }
        Set<String> ids = new TreeSet<>();
        if (!list.strip().equals("none")) {
            for (String s : list.split(",")) {
                ids.add(s.strip());
            }
        }
        ids.add(id);
        Files.writeString(configFile, PropertiesText.set(read(configFile), "dashboard.connectors", String.join(",", ids)),
                StandardCharsets.UTF_8);
    }

    /** A removed connector leaves the dashboard's list, if link.properties has one. */
    private void stopOffering(String id) throws IOException {
        if (!Files.exists(configFile)) {
            return;
        }
        String list = load(configFile).getProperty("dashboard.connectors");
        if (list == null || list.isBlank() || list.strip().equals("none")) {
            return;
        }
        Set<String> ids = new TreeSet<>();
        for (String s : list.split(",")) {
            if (!s.strip().equals(id)) {
                ids.add(s.strip());
            }
        }
        Files.writeString(configFile, PropertiesText.set(read(configFile), "dashboard.connectors",
                ids.isEmpty() ? "none" : String.join(",", ids)), StandardCharsets.UTF_8);
    }

    /**
     * Writes the knurgN file and its secrets file, then loads them as knura-link would. If that
     * fails, puts both back and throws, so a bad change never sticks.
     *
     * @param secrets the secrets file's new text, or null to leave it alone
     */
    private void change(Path actions, String rulesText, Path secretsFile, String secrets) throws IOException {
        String oldRules = read(actions);
        String oldSecrets = Files.exists(secretsFile) ? read(secretsFile) : null;
        Files.writeString(actions, rulesText, StandardCharsets.UTF_8);
        if (secrets != null) {
            PrivateFiles.replace(secretsFile, secrets);
        }
        Knurgn next;
        try {
            next = KnurgnConfig.load(actions, clock);
        } catch (IllegalArgumentException | IOException e) {
            Files.writeString(actions, oldRules, StandardCharsets.UTF_8);
            if (secrets != null) {
                if (oldSecrets == null) {
                    Files.deleteIfExists(secretsFile);
                } else {
                    PrivateFiles.replace(secretsFile, oldSecrets);
                }
            }
            throw e;
        }
        engine.replace(next);
    }

    private static Path secretsFile(Path actions, Properties rules) {
        return actions.toAbsolutePath().getParent().resolve(rules.getProperty("secrets.file", SECRETS_FILE).trim());
    }

    private String newSecret(String type) {
        if (type.equals("ntfy")) {
            StringBuilder topic = new StringBuilder("knura-"); // about 103 random bits: the topic is the password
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

    static String id(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("a connector name uses 1 to 64 letters, digits, '.', '_' or '-'");
        }
        return id;
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static Properties load(Path file) throws IOException {
        Properties p = new Properties();
        p.load(new StringReader(read(file)));
        return p;
    }

    /** A connector that doesn't exist: 404. */
    static final class NotFound extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        NotFound(String message) {
            super(message);
        }
    }
}
