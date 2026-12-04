package io.knura.link;

import io.knura.core.log.Logs;
import io.knura.knurgn.Knurgn;
import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

/**
 * The home link: {@code knura-link [config-file]} runs it, with its setup page on
 * {@code http://127.0.0.1:8428/}; {@code knura-link open [config-file]} opens that page in your
 * browser; {@code knura-link pair [config-file]} pairs it in a terminal instead, with a code from
 * a hosted Knura account's dashboard. The default config file is {@code link.properties} in the
 * current folder.
 */
public final class Main {
    private static final System.Logger LOG = System.getLogger("knura-link");
    static final String DEFAULT_CONFIG = "link.properties";

    private Main() {}

    public static void main(String[] args) throws IOException {
        String command = args.length > 0 && (args[0].equals("pair") || args[0].equals("open")) ? args[0] : "run";
        int rest = command.equals("run") ? args.length : args.length - 1;
        if (rest > 1 || (args.length > 0 && args[args.length - 1].startsWith("-"))) {
            System.err.println("usage: knura-link [config-file]        run the home link (default: " + DEFAULT_CONFIG + ")");
            System.err.println("       knura-link open [config-file]   open its setup page in your browser");
            System.err.println("       knura-link pair [config-file]   pair it in this terminal, with a code from your account's dashboard");
            System.exit(2);
        }
        Path configFile = Path.of(rest == 1 ? args[args.length - 1] : DEFAULT_CONFIG).toAbsolutePath();
        System.exit(switch (command) {
            case "pair" -> pair(configFile);
            case "open" -> open(configFile);
            default -> run(configFile);
        });
    }

    static String version() {
        String v = Main.class.getPackage().getImplementationVersion();
        return v == null ? "dev" : v;
    }

    private static int pair(Path configFile) throws IOException {
        String code = readCode();
        try {
            PairingCode pairing = PairingCode.parse(code);
            LinkConfig.save(configFile, pairing);
            System.out.println("Paired with " + pairing.url().getHost() + " (account " + pairing.owner() + ").");
        } catch (IllegalArgumentException e) {
            System.err.println("knura-link: " + e.getMessage());
            return 1;
        }
        System.out.println("Start the home link with: knura-link. Then add what taps can do on its setup page (knura-link open).");
        return 0;
    }

    /** Opens the running home link's setup page, signed in. */
    private static int open(Path configFile) throws IOException {
        var link = LinkPage.savedLink(configFile.getParent());
        if (link.isEmpty()) {
            System.err.println("knura-link isn't running from " + configFile.getParent() + ". Start it with: knura-link");
            return 1;
        }
        System.out.println("Opening the setup page. If no browser opens, paste this link into one on this computer:");
        System.out.println(link.get());
        browse(link.get());
        return 0;
    }

    private static void browse(String url) {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        List<String> command = os.startsWith("windows") ? List.of("rundll32", "url.dll,FileProtocolHandler", url)
                : os.startsWith("mac") ? List.of("open", url) : List.of("xdg-open", url);
        try {
            new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException e) {
            // No browser here (a server, say): the link printed above still works.
        }
    }

    /** Reads the code without echoing it, since it holds the home link's login. */
    private static String readCode() throws IOException {
        Console console = System.console();
        if (console != null) {
            char[] typed = console.readPassword("Paste the pairing code from the dashboard (it won't show): ");
            return typed == null ? "" : new String(typed);
        }
        System.err.println("Paste the pairing code from the dashboard, then press Enter:");
        String line = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)).readLine();
        return line == null ? "" : line;
    }

    private static int run(Path configFile) throws IOException {
        if (!Logs.setUp("knura-link", configFile)) {
            return 1;
        }
        Clock clock = Clock.systemUTC();
        Activity activity = new Activity(clock);
        Logger.getLogger("").addHandler(activity.logHandler(ZoneId.systemDefault()));
        int port;
        try {
            port = LinkConfig.pagePort(configFile);
        } catch (IllegalArgumentException e) {
            System.err.println("knura-link: bad config: " + e.getMessage());
            return 1;
        }
        if (port == 0 && !Files.exists(configFile)) {
            System.err.println("knura-link: " + configFile + " not found.");
            System.err.println("Add a home link on your account's dashboard, then run: knura-link pair");
            return 1;
        }
        LiveEngine engine = new LiveEngine(activity);
        LinkHome home = new LinkHome(configFile, clock, engine);
        LinkRunner runner = new LinkRunner(engine, clock);
        try {
            Knurgn knurgn = home.load();
            LOG.log(Level.INFO, String.format("%d knot(s) with actions, %d connector(s), from %s", knurgn.knotCount(),
                    knurgn.connectorIds().size(), home.actionsFile()));
            if (home.paired()) {
                LinkConfig config = home.config();
                for (String id : config.dashboardConnectors() == null ? Set.<String>of() : config.dashboardConnectors()) {
                    if (!knurgn.connectorIds().contains(id)) {
                        throw new IllegalArgumentException("dashboard.connectors names " + id + ", which isn't in "
                                + home.actionsFile().getFileName());
                    }
                }
                runner.start(config, home.offered());
            }
        } catch (IllegalArgumentException e) {
            System.err.println("knura-link: bad config: " + e.getMessage());
            engine.close();
            return 1;
        }
        LinkPage page = null;
        if (port != 0) {
            try {
                page = new LinkPage(home, runner, activity, clock, version(), port);
            } catch (java.net.BindException e) {
                System.err.println("knura-link: port " + port + " is in use, so the setup page can't start;"
                        + " is knura-link already running? Pick another with page.port in " + configFile.getFileName());
                engine.close();
                return 1;
            }
            LOG.log(Level.INFO, "setup page at http://127.0.0.1:{0,number,#}/; open it with: knura-link open", page.port());
            if (!home.paired()) {
                LOG.log(Level.INFO, "not paired yet; pair on the setup page, or with: knura-link pair");
                System.err.println("Open this link on this computer to set up the home link:");
                System.err.println(page.signInLink());
            }
        }
        CountDownLatch done = new CountDownLatch(1);
        LinkPage shown = page;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (shown != null) {
                shown.close();
            }
            runner.stop();
            engine.close();
            done.countDown();
        }));
        try {
            done.await();
        } catch (InterruptedException e) {
            return 0;
        }
        return 0;
    }
}
