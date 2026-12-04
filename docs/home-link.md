# Home link

The home link runs your knurgN actions at home for taps that a **hosted Knura account** checks.
The hosted account holds your tag keys and verifies each tap; the home link receives the taps it
found genuine and new, and hands them to knurgN, which runs your rules: Home Assistant, the
Matter bridge, signed webhooks.

It dials out to the hosted account over a WebSocket (`wss://`), so your home network needs no
open ports, port forwarding or tunnel. If you run your own knurd instead, you don't need the
home link: knurd runs knurgN itself.

```
phone tap -> tap.knura.io -> hosted account (checks the tap) ==wss==> knura-link -> knurgN -> Home Assistant
```

## What it needs

- Java 21 on a computer that stays on at home, on the same network as Home Assistant
  (a Fedora box, a Raspberry Pi 4 or 5, a NAS).
- A hosted Knura account on a plan that includes the home link.
- knura-link itself: unzip `knura-link-<version>.zip` from a Knura release, or build it from
  source with `./gradlew :knura-link:installDist` (it lands in
  `knura-link/build/install/knura-link/bin/`). Rebuild after pulling new code.

## Set it up

1. On the account's dashboard, open **Connections**, then **Home links**, give it a name (like
   `fedora`) and press **Add home link**. The dashboard shows a pairing code once. It holds the
   home link's login, so don't share it.
2. On the computer at home, start knura-link in the folder you want to keep its settings in:

   ```sh
   mkdir -p ~/knura-link && cd ~/knura-link
   knura-link
   ```

   It prints a sign-in link for its setup page, `http://127.0.0.1:8428/signin?key=...`. Open it
   in a browser on the same computer. Later, `knura-link open` (run in the same folder) opens
   the page again, signed in.
3. The setup page walks you through the rest:
   - **Pair with your account**: paste the code and press **Pair**. This writes
     `link.properties` and `link-secrets.properties` (readable by you only), and the home link
     connects.
   - **Add what taps can do**: add a Home Assistant automation (**Find it** looks for Home
     Assistant at the usual addresses, **Make one** makes a webhook ID to paste into the
     automation), the Matter bridge, or a webhook. A webhook or the bridge gets a new `whsec_`
     signing secret, shown once to copy. **Send a test** sends each one a test event. They're
     saved in `knurgn.properties` and `knurgn-secrets.properties`, the same files knurd uses.
   - **Try a tap**: on the dashboard, open a tag and under **When it's tapped** switch on a
     connector, then tap the tag. The page shows the log as the tap arrives.

   After that the page shows the home link's status, recent taps, connectors, logs, and
   settings to pair again or unpair.

### Or in a terminal

`knura-link pair` asks for the pairing code instead (it doesn't show while you paste). Then
write the rules yourself in `knurgn.properties`, with secrets in `knurgn-secrets.properties`
(`chmod 600`); they're the same files as knurd's (see the README's knurgN section and
[home-assistant.md](home-assistant.md)). For example, for Home Assistant:

```properties
# knurgn.properties
knot.04406B02936980.name=desk-tag
knot.04406B02936980.actions=home
homeassistant.home.url=http://192.168.1.234
```

```sh
(umask 077; printf 'home=%s\n' "<your Home Assistant webhook id>" > knurgn-secrets.properties)
```

Start it with `knura-link`. It prints `connected to ...; waiting for taps`, and the dashboard
shows the home link as connected. Tap a tag: the log shows `tap 04406B02936980:62 from the
hosted account: 1 action(s) started`, then knurgN's own line saying whether Home Assistant took
it. Rules you edit by hand are read when knura-link starts, so restart it after a change.

### The setup page

- It listens on `127.0.0.1` only, port 8428. Set `page.port=8429` in `link.properties` for
  another port, or `page.port=off` to turn it off (then pair with `knura-link pair`).
- It only answers a browser that opened the sign-in link. The link has a new random key each
  time knura-link starts, saved in `link-page.properties` (readable by you only) for
  `knura-link open`. Other people on the computer can't use the page.
- On a computer without a screen, like a Raspberry Pi, reach it from your own computer through
  SSH: `ssh -L 8428:127.0.0.1:8428 pi@knura-pi`, then open the sign-in link there.
- Edits you make by hand to the files stay: the page changes only the lines it needs to.

## Keep it running

As a systemd user service, so it starts with the computer:

```ini
# ~/.config/systemd/user/knura-link.service
[Unit]
Description=Knura home link
After=network-online.target

[Service]
WorkingDirectory=%h/knura-link
ExecStart=%h/knura/knura-link/bin/knura-link
Restart=on-failure
RestartSec=30

[Install]
WantedBy=default.target
```

```sh
systemctl --user daemon-reload
systemctl --user enable --now knura-link
loginctl enable-linger "$USER"   # keep it running when you're logged out
journalctl --user -u knura-link -f
```

To see more, such as every action attempt and how long it took, add `log.level=debug` to
`link.properties` and restart it. [Troubleshooting with logs](logs.md) has the details.

## Choose actions on the dashboard

Instead of writing a knot rule for every tag, you can pick what a tag does on the account's
dashboard: open the tag and choose from the connectors your home link offers. When it
connects, the home link tells the account the **ids** of the connectors in your
`knurgn.properties` (like `living-room`), never their addresses or secrets. A tag with a
choice runs those connectors instead of its knot rule; a tag with none keeps using its rule.

To offer only some connectors, or none, add this to `link.properties` and restart knura-link
(connectors added on the setup page join the list by themselves):

```properties
# only these may be chosen on the dashboard
dashboard.connectors=living-room
# or turn dashboard choices off
dashboard.connectors=none
```

The home link checks every choice against this list, so the account can never run a connector
you didn't offer. It prints the list when it starts: `the dashboard can choose living-room`.

## Tag names from the dashboard

When a tag has a name on the dashboard (or in the Android app, which shares names with the
account), each tap brings it home, and every action gets it as
`"name"` in the event, next to `"knot"`:

```json
"data":{"id":"04356B02936980:12","knot":"04356B02936980","name":"Front door","uid":"04356B02936980",...}
```

In a Home Assistant automation that's `{{ trigger.json.data.name }}`, handy for a
notification. `"knot"` doesn't change: it is still the knot rule's name, or the UID if the tag
has no rule, so renaming a tag on the dashboard never breaks an automation that matches on it.
The name is only a label; the home link drops control characters and cuts it to 40 characters.

## How it stays safe

- The home link only connects out, to a `wss://` address, and logs in with a token in the
  `Authorization` header. The token lives in `link-secrets.properties`, which it refuses to read
  if other users can, and it is never logged.
- Each message names a tag UID, its counter and the tap time, and the tag's dashboard name and
  the connector ids chosen on the dashboard, if any. The account can only pick among the connectors you offer
  (`dashboard.connectors`); it can't add one, change where one goes or see its secret. Your
  connector secrets (Home Assistant webhook ids, webhook keys) never leave home.
- A tap that arrives twice runs once, and a tap that arrives more than 30 seconds late runs
  nothing, so a link that reconnects after an outage doesn't replay old taps.
- Removing the home link on the dashboard cuts it off at once; the setup page then says so, and
  **Settings**, **Pair again** takes a new code. Your connectors stay.

## Troubleshooting

- **`the hosted account refused this home link (HTTP 403)`**: the home link was removed on the
  dashboard, or the account's plan no longer includes it. Add it again, and pair with the new
  code in the setup page's **Settings** (or delete `link.properties` and
  `link-secrets.properties` and run `knura-link pair`).
- **`port 8428 is in use`**: another knura-link is already running from some folder; stop it,
  or set `page.port` to another port.
- **`reconnecting in N s` over and over**: the computer can't reach the internet, or the
  address in `link.properties` is wrong.
- **Connected, but a tap does nothing**: check the tag's UID in `knurgn.properties` (`no knot
  rule for this tag` in the log), and the connector's own log line for the answer it got.
