# Changelog

## Unreleased

## 0.9.0 (2026-12-28)

knura-core on Maven Central: Java projects can now add `io.knura:knura-core` with one line.

- knura-core is set up to publish to Maven Central as `io.knura:knura-core`, from this release on
  ([Publishing knura-core](docs/publishing.md)).
- Security alerts held back by the spam limit (one per kind every 10 minutes, 20 an hour) now say so
  in the log, with when the next one can go.
- Dashboard: "Mark all read" in Notifications now clears the bell. Read stopped taps leave the list, and
  problems that still need fixing stay listed without lighting the bell again until something new comes up.

## 0.8.0 (2026-12-13)

Phone alerts with [ntfy](https://ntfy.sh): a tap can buzz your phone, and knurd can warn you when
something looks wrong.

- **Phone alerts with ntfy**: a new knurgN connector sends a push notification to your phone
  when a tag is tapped, like "Pantry was tapped at 7:42 PM", through [ntfy](https://ntfy.sh)
  (the free public server or your own). Set `ntfy.<id>.url`, put the topic in the secrets file
  (and `<id>.token=tk_...` for a locked topic), and optionally choose the title, message,
  priority and emoji tags; `{name}`, `{knot}`, `{time}` and `{phone}` are filled in. Alerts never
  carry the tag's UID, counter or a tap link, and never have action buttons. Without a token the
  topic must be at least 16 characters. See [docs/ntfy.md](docs/ntfy.md).
- **Security and health alerts to your phone**: knurd can send its own alerts through a phone
  alert (ntfy) connector when a tap fails checking, an old tap link is opened again, knurd starts,
  or the master key has no backup (once a week until there is one). Turn them on in the
  dashboard's **Settings → Security alerts**, with a switch per kind and **Send a test**, or with
  `alerts.connector` and `alerts.events` in `knurd.properties`. They are rate limited (one per
  kind and tag every 10 minutes, 20 an hour) and never carry a tag's UID, tap number or link. See
  [docs/ntfy.md](docs/ntfy.md#security-and-health-alerts).
- **Phone alerts on the dashboard and setup pages**: the self-hosted dashboard's **Add an
  action** now has **Phone alert**. It fills in ntfy.sh, makes a long random topic, shows a QR code
  to subscribe in the ntfy app, and has a live preview of the alert while you pick its title,
  message, priority and icon; an access token for a locked topic is optional. The setup page's
  step 6 offers **Send me a phone alert** first, and knura-link's setup page has **Phone alert**
  too. The admin API's connection endpoints take `ntfy` with these settings (see
  [docs/setup-api.md](docs/setup-api.md)); the topic and token are shown only when made, never
  listed.

## 0.5.0-alpha to 0.7.0 (2026-10-28 to 2026-12-04)

Everything below was released across v0.5.0-alpha, v0.6.0-alpha, v0.6.1 and v0.7.0; see each
[release](https://github.com/knura-dev/knura/releases) for its pull requests.

- knura-link now tells the hosted account which version it is when it connects, so the
  dashboard can show it and say when a newer knura-link is out. Nothing else is sent.
- **A setup page for the home link**: knura-link now has its own page at
  `http://127.0.0.1:8428/`, in the same look as knurd's. Start `knura-link` and open the sign-in
  link it prints (or run `knura-link open`): paste the pairing code, add Home Assistant, the
  Matter bridge or a webhook with **Find it**, **Make one** and **Send a test**, then watch a tap
  arrive. Afterwards it shows the connection, recent taps, connectors, logs, and pairing again or
  unpairing. Connector changes apply at once and are offered to the dashboard without a restart.
  knura-link now starts unpaired and waits for the page, starts without a `knurgn.properties`, and
  keeps running when the account turns it down, so you can pair again from the page. The page
  only listens on this computer and only answers a browser signed in with that link
  (`page.port` changes the port or turns it off). See [docs/home-link.md](docs/home-link.md).
- The Inter and JetBrains Mono fonts moved into knura-core, shared by knurd's pages and
  knura-link's, and so did the helper that edits `.properties` files while keeping comments.
- **Settings icon**: the Android app and the self-hosted dashboard now show a gear for Settings,
  the same one as the setup wizard and the hosted dashboard. It used to look like a sun.
- **Android app 0.12.0, a new look**: the app now matches the redesigned dashboards. It is built
  from Material components (app bar, navigation bar, cards, chips, switches, sheets and dialogs)
  with one type scale in Inter and JetBrains Mono, which now ship inside the app, flat grey cards
  instead of the orange glow, and orange only for the **Check a tap** button. Holding a tag
  happens in a sheet that slides up over the page you were on, and results get a calm page of
  their own, with **Name this tag** after setting one up. Tags show the icon picked for them on
  the dashboard, the Tags tab has a search field, a tag's page has taps per day for 14 days, and
  tapping any tap shows its details. Taps use the dashboards' words: **Genuine**, **Copied link**
  and **Not genuine** (the last two are **stopped**), in the app, its notifications and its
  widgets. A tag with no name shows as "Tag" and the end of its UID, as on the dashboards. The
  walkthrough's examples are now a desk, a shelf or a lamp.
- **New dashboard look**: the dashboard now matches the new setup page, with flat panels, a
  labeled sidebar (a menu on phones) and the Inter and JetBrains Mono fonts bundled in knurd.
  Home shows four numbers with the change since the period before, taps per day with stopped taps
  in red, recent taps and the health checks. Tags and Taps are tables with search, sorting,
  filters and pages; click a tap to see its details in a side panel. The time range (today, 7, 14
  or 30 days) sits in the top bar. Logs are easier to read and follow new lines by default.
  Settings can match light or dark to your device and has **Run the setup wizard again**.
  Questions like "Remove this phone?" are now asked in the page instead of a browser pop-up, and
  Ctrl+K (⌘K on a Mac) jumps to any page, tag or common task.
- **New look for the setup page** (`/setup`): the same calm, flat style as the redesigned
  dashboards, with a step list on the left, one step per page and a Back/Continue bar that stays in
  view. Inter and JetBrains Mono now ship inside knurd (served at `/fonts/`), so the page uses them
  even with no internet; before, it fell back to the system font. Sign out, Make a new recovery kit
  and Make a new webhook id now ask inside the page instead of a browser pop-up, the current step
  no longer looks greyed out, and a sun/moon button switches light or dark (shared with the
  dashboard).
- The knurgn-matter container image now runs on Node.js 24 (was 22, which reaches end of life on
  April 30, 2027). The knura-resolver README now says Node.js 24.x and explains how to move an
  existing function to a newer runtime.
- **Themes in the dashboard**: Settings has a new Appearance section. Pick an everyday theme
  (Default, Midnight for true black, Mono in plain grey, or Your color with six accents), and turn
  on **Holiday themes by date** (on by default) to get Valentine's Day, 4th of July, Halloween,
  Thanksgiving, Christmas and New Year's looks automatically in their date windows. A holiday can
  also be picked to keep it on all year. Saved on each browser, like light and dark. Status colors
  never change, and the snow, lights and other movement stop when the device asks for less motion.
- Android app 0.11.0: the same themes in the app, in a new **Appearance** section of Settings
  (Light or dark, Theme, Your color's accents, Holiday themes by date, and the holidays to keep one
  on all year). Holidays add a greeting, a decoration under the header, lights around the tap
  button and gentle snow, embers, leaves, hearts, stars or confetti, which stay still when the
  phone has animations turned off. Midnight is always dark.
- **Security fixes (re-audit, November 2026):**
  - The admin API now refuses browser requests whose `Host` is another web site's name (DNS
    rebinding): without a token, only IP addresses, `localhost` and local names (no dots, or
    ending in `.local`, `.lan`, `.home.arpa`, `.internal`, `.ts.net`) are answered. Before, a web
    page could point its own name at 127.0.0.1 and set the first setup page password.
  - Backups and recovery sheets (`/v1/backup/file`, `/v1/backup/sheet`) now need a browser that
    signed in with the page password in the last 30 minutes (else `401 sign_in_again`), and are
    never given to phone tokens, so a lost phone can't hand out the master key.
  - Android app 0.10.2: a tap handed over from the browser (`knura://tap?q=...`) is only sent
    after you press **Send**, because any web page or message can open that link.
- Android app 0.10.1: removes the "Taps with the app closed" check from 0.9.2, which was only for
  finding out why some phones send tags to the browser.
- **Who can use this tag**: each tag can be set to Anyone (the default, unchanged), My phones (only
  taps signed by a paired phone), or Only these phones. It's on the tag's page in the dashboard
  and at `PUT /v1/tags/<uid>/who`, and is saved in `knurd-tags.properties`. A tap that isn't allowed
  runs nothing and comes back `refused` (403) without using the tap up. Its browser page has an
  **Open in Knura** button that passes the tap to the app to sign. `GET /v1/tags` shows `who`, and
  the dashboard shows refused taps as Not allowed and names the phone on signed taps.
- Android app 0.10.0: opens taps handed over by that button (`knura://tap?q=...`) and sends them
  signed to its own server, and says "Not allowed" when a phone isn't on a tag's list.
- Android app 0.9.2: after a tap held to the open app, the result says which app Android would
  give that tag to while Knura is closed. When a browser claims tag links (so closed-app taps go
  unsigned), a box explains how to clear its default and points to its settings.
- Android app 0.9.1: tapping a tag whose link points straight at knurd through Tailscale Funnel
  (`https://<computer>.<tailnet>.ts.net/tap?...`) now opens the app and signs the tap too, not
  only tap.knura.io links.

- **Signed taps**: a paired phone can sign a tap with a key in its secure hardware, so knurd knows
  which phone tapped. New `POST /tap` on the public tap port (signature checked before the tag,
  so a bad one can't use the tap up), `GET`/`POST /v1/tap-keys` on the admin API for a phone to
  send its two public keys, `signedTaps` in `GET /v1/status`, and `tapper` in webhook and Home
  Assistant events and in `GET /v1/taps`. New `TapSignature` in knura-core. Keys live in
  `knurd-tap-keys.properties` and stop counting when the phone is removed. Every tag still works
  for anyone; choosing who can use a tag comes next. See docs/signed-taps.md.
- Android app 0.9.0: makes the phone's tap keys and sends them to knurd; tapping one of your tags
  opens the app by itself (tap.knura.io links), signs the tap and shows **Done**. Anyone else's
  tags still open in the browser.

- knurd: optional **Prometheus metrics** at `/metrics` on a port of its own (`metrics.port`, off
  by default; `metrics.listen.host` defaults to 127.0.0.1). Taps by result, tap check time,
  actions started and how they ended, plus JVM health (memory, threads, garbage collection, CPU,
  open files). Totals only, no tag UIDs or names. Same network rules as the admin port. See
  docs/metrics.md.
- Dashboard: **Settings → Open this page from other devices**, so a phone or laptop on the home
  Wi-Fi can open the dashboard over HTTPS. Shows the address, a QR code, and the certificate's
  SHA-256 fingerprint to check against the browser's warning. Turning it off keeps the Wi-Fi
  listener for paired phones but refuses browsers. New `GET`/`PUT /v1/settings/other-devices`,
  saved as `admin.lan.browser`.
- Android app 0.8.4: the Settings button uses the same gear icon as the dashboards.
- Dashboard: **Keys and backup** (download a backup file with a new six-word passphrase, or the
  recovery sheet; how to restore), **Logs** (the end of `log.file`, filtered by level or text,
  followed live, downloaded, or copied for a bug report with tag UIDs and addresses hidden), and
  more **Settings** (public address, tokens, settings folder, log detail). New `GET /v1/logs`;
  `PUT /v1/settings` takes `logLevel` (used at once); `GET /v1/settings` adds `logLevel`, `folder`
  and `codeClone`.
- **Warns when the settings folder is inside a code checkout** (a folder with `.git`), where
  deleting the checkout to download Knura again would delete the master key too: on the dashboard,
  in knurd's start-up log, and from `knurctl backup create` when the backup would land in one.
- Dashboard: **Actions** page (add Home Assistant, a Matter bridge or a webhook; edit; remove;
  make a new secret; "Send a test" to one action; whether each one answered its last tap) and
  **Phones and readers** page (pair a phone with a QR code, remove one, USB reader commands).
  Home's health check now says when an action isn't answering. New `POST
  /v1/connections/<type>/<id>/test`, `DELETE /v1/phones/<name>`, and `last` in
  `GET /v1/connections`.
- **Tag names sync between the Knura app and your own knurd**, like they already did with a hosted
  account: a rename on the dashboard shows in the app, and a rename in the app shows on the
  dashboard. The newest change wins. `GET /v1/tags` adds `name` and `nameChanged`, and the app's
  `POST /v1/tags/<UID>` is now answered (docs/setup-api.md).
- **Dashboard** at http://127.0.0.1:8425/, signed in with the setup page's password: Home (is
  everything working, health checks that link to the fix, a genuine-taps chart, your last tap),
  Tags (each tag's week of taps; rename, icon, switch actions on and off, send a test), Taps (the
  history, filtered by result, tag and time, downloads as CSV or JSON) and Settings (rename, change
  the password, light or dark). The setup page's last step opens it, and so does the desktop app.
- Taps are kept for a year in `knurd-taps.log` when the admin API is on, so the history survives
  restarts. `GET /v1/taps` takes `uid=` and `result=ok|stopped` and up to 1000 taps; new
  `GET /v1/taps/days` counts them per day.
- **Installers** with Java included (docs/install.md), built for each release by the new
  Installers workflow: `.deb` for Ubuntu/Debian and Raspberry Pi (x86-64 and ARM64) and `.rpm` for
  Fedora, which run Knura as a `knura` system service with settings in `/var/lib/knura`; `.msi`
  for Windows and `.pkg` for Mac (paused for now: not in releases yet), which add a Knura app that starts Knura at sign-in and opens the
  setup page. Build one yourself with `packaging/build-installer.sh`.
- `knurd --home <folder> [--lan]`: makes the folder and a starter knurd.properties (new master key,
  admin API and setup page on, log file) on the first start. `--lan` also turns on the Wi-Fi
  listener and makes a one-time **setup code**, so a Raspberry Pi with no screen can be set up from
  a laptop or phone: the first password from another device needs it.
- Setup page step 3: the Tailscale permission command names the user Knura runs as (`knura` for
  the Linux service) instead of `$USER`.

- Setup page, step 4: **pair your phone from the page.** Name the phone and press "Show pairing
  code": knurd makes its TLS certificate, starts answering phones on your home Wi-Fi (a new
  `admin.lan.port` listener, 8426, TLS only, while this computer keeps plain HTTP on
  127.0.0.1:8425), lets the phone set tags up, and shows a QR code for the Knura app. No terminal
  and no restart, and it's all saved for the next start (`POST /v1/phones/pair`). If the app can't
  connect, the page offers the firewall command and this computer's other network addresses. A
  phone only counts as paired once the app has used its code. QR codes come from a small encoder
  in knura-core, so knurd still has no third-party dependencies.
- Android app 0.8.2: the pairing screen mentions the setup page as well as `knurctl admin pair-phone`.
- The setup page's tab icon is the plain Knura mark, without the dark square behind it.

- Setup page, step 6: **Make a new webhook id** for a Home Assistant connection whose id you
  lost. The automation to paste updates with the new one, and the old one stops working at once
  (`POST /v1/connections/<type>/<id>/secret`). Reloading the page on step 6 now asks for the tag
  again instead of carrying on without one.

- Setup page, step 6: for Home Assistant, choose what the tap does. "Show a notification" (the
  default, nothing to set up first) or "Turn a light on or off" with your light's entity id. The
  automation to paste follows your choice.

- Setup page, step 5: the "Tap verified" rings are centred and no longer cut off, and the
  animation plays once when the tap arrives instead of again each time you pick an icon.

- Setup page, step 3 now sets up Tailscale for you: it checks Tailscale is installed and signed
  in, turns on Funnel for the tap port with one button (`POST /v1/tailscale/funnel`), and saves
  the Funnel address as `public.url`. If Tailscale needs something first, the page shows the
  link to allow Funnel or the one command to run. Or type your own https address. Step 5 now
  warns when there's no address yet (a tag set up then can't be tapped from a phone), explains
  taps that arrived but failed (wrong key, a reused link, a broken link) instead of waiting, and
  tells you how to test with `knurctl tap` on a USB reader.

- The setup page. With the admin API on, knurd serves a seven-step setup page at
  `http://127.0.0.1:8425/setup`: name this Knura and set its password, save the recovery kit
  (required before the first tag), check that phones can reach `public.url`, pick a phone or
  reader, tap a first tag and name it, connect Home Assistant, Matter or a web service and send a
  test. It remembers where you got to, signs in again after a restart, and works on a phone-sized
  screen. The page is static files inside knurd with a strict Content-Security-Policy and nothing
  loaded from the internet. New admin requests for it: `POST /v1/backup/file` (a
  passphrase-locked backup of the settings folder, the same file `knurctl backup create` makes),
  `POST /v1/backup/sheet` (the printable recovery sheet), `GET /v1/reach` (asks `public.url`
  for `/health` from this computer) and `phones` in `GET /v1/settings`. Both downloads are
  recorded like knurctl's, so the backup reminder stops. Tailscale help, pairing a phone from the
  page and installers come next.
- The admin API can now change things, for the coming setup page. A browser signs in with a
  password (`POST /v1/password` sets the first one, from the Knura computer only; `POST
  /v1/session` signs in), kept as a PBKDF2-SHA256 hash in `knurd-admin-password` (chmod 600), with
  an `HttpOnly`, `SameSite=Strict` session cookie. Signed-in browsers, plaintext mode and the
  tokens in `admin.provision.tokens` may name this Knura (`knura.name`), label tags and give them
  icons (`knurd-tags.properties`), add, change and remove webhook, Home Assistant and Matter
  connectors (a new one's secret is made for you and shown once), choose what each tag does, run
  a tag's actions as a test (`POST /v1/tags/<UID>/test`, counter 0) and reload hand-edited actions
  files. Changes are written into the usual files, keeping comments, and checked by loading them
  as knurd would; a bad change is undone and refused. Good changes take effect at once, with no
  restart. Requests that change something or carry the session cookie need `X-Knura-Request: 1`
  and a matching `Origin`, so other web sites can't use a signed-in browser. Tag labels are sent
  with each tap as `"name"`. See docs/setup-api.md.
- Android app 0.8.1: with a hosted account, tag names are shared both ways. A rename in the app
  shows on the account's dashboard and a rename there shows in the app on its next refresh. The
  newest change wins; a rename made offline is sent later and only sticks if the tag wasn't
  renamed on the dashboard since. Names the app had before stay, unless the dashboard already
  named that tag. With your own knurd, names stay on the phone as before.
- Keeping the master key safe. `knurctl backup create` packs the settings folder into one
  passphrase-locked `.knurabackup` file (AES-256-GCM, key from PBKDF2-HMAC-SHA256 with 600,000
  rounds, JDK only, so no gpg), leaving out logs. `backup verify FILE` checks a copy opens and
  holds this folder's master key; `backup restore FILE` unpacks it into an empty folder, every
  file chmod 600, and never over an existing settings file. `backup sheet` writes a printable
  one-page recovery sheet (to `/dev/shm` when it exists, so it never touches the disk) with
  `master.key` and the tap.knura.io key as short hex rows, each with a two-character check that
  catches a typo on the row it is in; `backup restore --sheet` types it back in and rebuilds
  `knurd.properties`. `knurctl backup` says when this master key was last backed up, recorded in
  `knura-backup.properties` by a short key ID (no secrets). `init` now asks for a backup, and
  `provision` and knurd's startup log remind you until there is one. knurd's `/v1/status` gains
  `"backup":{"file":..,"sheet":..}` in master-key mode, and the Android app shows it under Server
  (Key backup). knurctl now also reads `master.key.file`, like knurd. New in knura-core:
  `io.knura.core.backup` (`BackupFile`, `RecoverySheet`, `BackupRecord`) and `OwnerKey.fromSeed`.
- Android app 0.8.0: a Check a tap tile for Quick Settings, and three home screen widgets: Last
  tap, Check a tap and Today (with the 7-day chart). Widgets show what the app last read and
  update whenever it checks the server.
  A Settings screen (gear on Home and Server): your name, theme (system, light or dark),
  vibration, the first-tag walkthrough, clearing notifications, the server, and links to the
  docs, source and Android's app settings. Fix: with a hosted account the app now gets its taps
  (it asked for 200, more than the account's limit of 100, so the chart and today stayed at 0).
- Android app 0.7.0: a tag screen (taps this week, tap counter, rejected taps, what the last tap
  ran, recent taps, rename and reset), notifications made by the app when it checks the server
  (rejected and replayed taps, new tags, tokens added or removed, server offline and back), and
  an animated five-step walkthrough for setting up a first tag.
- Android app 0.6.0: a new look. A bottom menu with Home, Tags, Taps and Server, and an orange
  button that starts Check a tap from any tab. Home greets you by time of day and shows the
  server with today's taps and a 7-day chart, the actions, and your tags with their last tap.
  Tags can be named on the phone. Taps are grouped by day and filter by Verified or Rejected.
  The tabs read the admin API after one unlock that lasts while the app is on screen, and the
  last answer is kept for next time. Welcome, pairing and the scan screen have a slowly moving
  orange glow and an animated Knura mark; results animate a check or a cross. Offline and empty
  screens, a two-pane home on open foldables, and vibration on tag found and on the result.
- Logging: knurd and knura-link take `log.level` (error, warn, info, debug, trace) and
  `log.file` in their config, and `KNURA_LOG_LEVEL` overrides the level for one run. Lines are
  now one per message with a time and level (no time under systemd, whose journal adds it). The
  log file keeps its name and rolls over at 10 MB, keeping 4 old files. Every line passes a
  filter that hides keys, tokens, claim codes and tap link MACs. Tap lines now say why a tap
  failed, where it came from and how long it took, and debug shows every action attempt.
  Startup messages go to the log too. See docs/logs.md. No new dependencies: this is the JDK's
  own logging, set up by `io.knura.core.log.Logs`.
- Home link: a tap message may carry the tag's dashboard name in `"name"`, and every action's
  event then has it too (`"name":"Front door"` after `"knot"`). `"knot"` is unchanged, so
  renaming a tag never breaks an automation. knura-link drops control characters and cuts the
  name to 40 characters. Webhook and Home Assistant bodies now JSON-escape the knot and name.
  `TapEvent` gains `name()`, and knurgN gains `onVerifiedTap` overloads that take it.
- Home link: actions chosen on the hosted account's dashboard. knura-link tells the account the
  ids of its connectors (`dashboard.connectors` in link.properties picks which, or `none`), and
  a tap message may name chosen connectors in `"actions"`; those run instead of the tag's knot
  rule, and only if offered. knurgN gains `connectorIds()` and
  `onVerifiedTap(uid, counter, tappedAt, connectorIds)`, and keeps connectors no knot uses.
  A home link address with no path (`wss://link.example.com`) now works.
- Home link (`knura-link`): runs your knurgN rules at home for taps a hosted Knura account has
  checked. It connects out over `wss://` with a token from the account's dashboard
  (`knura-link pair`), so no ports need opening; each message carries only the tag UID, counter
  and tap time, and your rules and connector secrets stay at home. Duplicate and late taps run
  nothing. See docs/home-link.md. knurgN gains `onVerifiedTap(uid, counter, tappedAt)` for taps
  verified elsewhere.
- Android app 0.4.0: pairs with a hosted Knura account as well as a knurd. A pairing code from a
  hosted account has no certificate fingerprint and an account address
  (`https://<host>/o/<owner>`); the app then checks the certificate the usual way. A hosted
  server answers the same admin API requests as knurd, so every tile works the same.
- Ready-to-use tags: a tag can ship locked with claim keys and a claim card, and
  `knurctl provision --from claim:CODE` moves it onto your own master key. The claim code
  format and keys are in knura-core (`ClaimCode`, `TagKeySet.claim`). See docs/claim-tags.md.
- Android app 0.3.2: "Claim a tag" claims a ready-to-use tag from its claim card, by QR code or
  typed code. knurd's phone relay takes `"from":"claim"` with the card's code in `"claim"`.
- Android app 0.3.3: pack cards. A claim card whose QR code has no UID
  (`knura://claim?code=...`) claims every tag of a pack; after each tag, **Claim next tag**
  goes on with the same card and counts the tags claimed. See docs/claim-tags.md.
- Android app 0.3.0: a new look in the Knura colors, with light and dark modes. Tap tiles pick
  the action, a "hold the tag" screen shows each step, and results get their own screen with the
  full log under "What knurd did". Status, tags and recent taps show as lists (taps marked
  Genuine, Replay, Rejected or Malformed, in the phone's time). Two columns on an unfolded
  foldable, a Knura launcher icon, and "Forget" now asks first.
- Android app 0.3.1: while the app is open it catches every tag itself, so a tag held to the
  phone before Start or during the unlock prompt no longer opens its link in the browser and
  cuts the session off.

## 0.3.0-alpha (2026-10-22)

- knurd: set tags up, reset and read them through a phone's NFC, for the Android app.
  The phone only relays messages between the tag and knurd, so tag keys never leave knurd. Off
  unless `admin.provision.tokens` names a token; see knurd.example.properties.
- Knura Android app (`android/`): set tags up, check and reset them with the phone's NFC. CI
  builds a test APK, and each release carries one. See docs/android-app.md.
- Android app: knurd status, tags and recent taps, like `knurctl admin status|tags|taps`.
- knurd admin API: `GET /v1/tokens` lists token names; `DELETE /v1/tokens/NAME` removes one
  (phone tokens only). The Android app uses it for "Remove a token".
- knurctl: `admin pair-phone NAME` makes a token for the app and shows a QR code to pair it.

## 0.2.0-alpha (2026-10-22)

- knurgN: Home Assistant connector (`homeassistant.<id>.url`) that starts an automation through
  its webhook trigger, with no login token. See docs/home-assistant.md.
- knurgN: a clear error when a secrets file line is missing its connector id, without printing
  the line.
- docs: a step-by-step Home Assistant guide, linked from the release setup guide.

## 0.1.0-alpha (2026-10-19)

First public alpha.

- knura-core: SDM (SUN) tap verification, per-tag keys from one master key (NXP AN10922), and
  NTAG 424 DNA commands (EV2 authentication and secure messaging) tested against real-tag traces.
- knurctl: set up, check and reset tags over a PC/SC reader; admin commands for knurd.
- knurd: tap endpoint with replay protection that survives restarts, tap pages for phones, and a
  separate read-only admin API with tokens, pinned TLS and an audit log.
- knurgN: signed webhooks (Standard Webhooks) with retries and a 30 second cutoff.
- knurgn-matter: Matter bridge showing tags as contact sensors in Apple Home, Google Home, Alexa
  and SmartThings.
- knura-resolver: tap.knura.io, so tags keep working when their server moves.
- Helm chart and container images for Kubernetes.
