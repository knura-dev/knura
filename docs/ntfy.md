# Phone alerts with ntfy

Tap a tag and get a notification on your phone, like "Pantry was tapped at 7:42 PM". No Home
Assistant and no server of your own: Knura sends the alert through
[ntfy](https://ntfy.sh), a free, open-source push service. You can use the public server at
ntfy.sh or run ntfy yourself.

```
tag ──tap──▶ phone ──▶ knurd (checks the tap) ──▶ knurgN ──HTTPS──▶ ntfy server ──▶ ntfy app on your phone
```

Good uses: "Dog fed", "Plants watered", "Mail checked", "Kids are home". Like every Knura action,
only taps that knurd has checked and never seen before send an alert.

> **Alpha.** Don't use taps for locks, garage doors or alarms yet: a tap proves the tag is
> genuine, not who tapped it.

## Before you start

- **Knura works with your phone**: tapping a tag shows "Tap verified". If not, follow
  [setup-from-release.md](setup-from-release.md) first.
- **Your knurd has the ntfy connector.** It's in v0.8.0 and later.
- Run the commands below in your settings folder, where `knurd.properties` is.

## The easy way: the dashboard or setup page

On the self-hosted dashboard, go to **Actions → Add an action → Phone alert**. Knura fills in
ntfy.sh, makes a long random topic, and shows a QR code: scan it with your Android phone's camera
(or, on iPhone, tap **+** in the ntfy app and type the topic), then press **Send a test**. You can
change the title, message, priority and icon there with a live preview, and add an access token
for a locked topic. The setup page's step 6 offers **Send me a phone alert** too, and so does
knura-link's setup page for a hosted account's home link.

The topic is shown only once. To subscribe another phone later, open the alert's **Edit** and
press **Make a new one**, then subscribe every phone to the new topic.

The rest of this page does the same by hand, in the settings files.

## 1. Pick a topic and subscribe

A **topic** is the channel your alerts go to. On ntfy.sh anyone who knows a topic can read its
alerts and send fake ones, so treat it like a password: make a long random one.

```sh
echo "knura-$(openssl rand -hex 10)"     # prints something like knura-7f3k9q2m8x4w1t6v2c5b
```

Install the **ntfy** app (Google Play, F-Droid or the App Store), tap **+**, and type that topic.
Leave the server as ntfy.sh unless you run your own.

## 2. Add the connector

Add the topic to the secrets file, which only you can read:

```sh
(umask 077; echo 'phone=knura-7f3k9q2m8x4w1t6v2c5b' >> knurgn-secrets.properties)
chmod 600 knurgn-secrets.properties
```

Then add the connector to `knurgn.properties`, and add `phone` to a tag's actions:

```properties
ntfy.phone.url=https://ntfy.sh
knot.04516B02936980.name=pantry
knot.04516B02936980.actions=phone
```

Restart knurd so it reads the new settings. Tap the tag:
your phone should buzz within a few seconds.

## 3. Change what it says (optional)

```properties
ntfy.phone.title=Knura
ntfy.phone.message={name} was tapped at {time}
ntfy.phone.priority=default
ntfy.phone.tags=dog
```

| Setting | What it does | Default |
| --- | --- | --- |
| `title` | The notification's title, up to 80 characters | `Knura` |
| `message` | The text, up to 200 characters | `{name} was tapped at {time}` |
| `priority` | `min` (no sound), `low`, `default`, `high` or `urgent` (long buzz) | `default` |
| `tags` | Up to 5 [ntfy emoji names](https://docs.ntfy.sh/emojis/), separated by commas | none |

Title and message can use:

- `{name}`: the tag's name from the dashboard or the app, or its knot name if it has none
- `{knot}`: the knot name from `knurgn.properties`
- `{time}`: when it was tapped, in this computer's time zone
- `{phone}`: which paired phone tapped, or "a phone" for a tap from a plain browser

One connector can serve many tags, since `{name}` tells them apart. For different wording on
different tags, add a second connector (`ntfy.dog.url=...` with its own topic line).

## Security and health alerts

knurd can also use a phone alert to tell you when something looks wrong, separate from what your
tags do:

| Event | Alert | Setting |
| --- | --- | --- |
| A tap fails checking | "A tap failed checking": wrong key, so it may be a copied or fake tag (high priority) | `rejected` |
| An old tap link is opened again | "An old tap link was opened again", naming the tag. Usually a phone reopening an old tab. Nothing ran. | `replayed` |
| knurd starts | "Knura started", so you notice a crash or a reboot | `restarted` |
| The master key has no backup | "Your master key has no backup", at start-up and once a week until there is one | `backup` |

Turn them on in the dashboard under **Settings → Security alerts**: pick the phone alert to send
them to, switch each kind on or off, and press **Send a test**. Or in `knurd.properties`:

```properties
alerts.connector=phone-alerts
alerts.events=rejected,replayed,restarted,backup
```

Leave `alerts.events` out for all four. To stop someone flooding your phone with bad links, knurd
sends at most one alert per kind (and tag) every 10 minutes, and 20 an hour in all. An alert
held back by that limit shows in the log ("held back a rejected alert ... next one can go at
9:14 PM"), so a quiet phone isn't a mystery. Like tap
alerts, they never carry a tag's UID, tap number or link, and they use their own title, priority
and icon, not the connector's look. While alerts go to a phone alert, it can't be removed; turn
alerts off or pick another first.

## Your own ntfy server

Use its address instead of ntfy.sh, with no topic in it:

```properties
ntfy.phone.url=http://192.168.1.20:2586
```

Plain `http://` is only allowed for this computer or a private network address written as
numbers; anything else must be `https://`. If your server locks topics with access control, make
an access token for Knura (`ntfy token add knura` on the server) and add it to the secrets file
next to the topic. With a token, the topic can be short.

```
phone=alerts
phone.token=tk_AgQdq7mVBoFD37zQVN29RhuMzNIz2
```

## What's sent, and what isn't

Each alert is one HTTPS POST to the server with the topic, title, message, priority and tags. It
never includes the tag's UID, its tap counter or a tap link. ntfy.sh is not end-to-end encrypted
and keeps messages for a few hours for phones that were offline, so keep personal details out of
your wording.

- The topic and token live only in `knurgn-secrets.properties`, are never logged, and travel in
  the request body, not the address.
- Redirects are never followed.
- Alerts are plain text. Knura never adds ntfy's action buttons, because a button pressed on a
  phone isn't a verified tap and must never run anything.
- Failed sends (network errors, 429, 5xx) are retried after 1, 2 and 4 seconds, and dropped 30
  seconds after the tap. ntfy can't tell a retry from a new message, so very rarely an alert
  shows twice.
- The free ntfy.sh server limits how many messages one address can send a day. Normal use is far
  below it.

## Troubleshooting

- **Nothing arrives.** Check the topic in the ntfy app matches the one in the secrets file
  exactly, and that the app is subscribed to the right server. Then look in knurd's log for
  `action=phone`: `delivered` means ntfy took it.
- **knurd won't start and mentions the topic.** Without a token the topic must be at least 16
  characters, and only letters, digits, `_` and `-`.
- **The log says `refused` with `HTTP 403`.** The topic is locked on your server: add `phone.token=`.
- **The log says `HTTP 429`.** ntfy.sh's daily limit for this address was
  reached; it resets the next day.
