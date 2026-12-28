# Security

Knura is alpha software. Please don't use it yet to protect anything where a failure would hurt
people or property.

## Reporting a vulnerability

Please report security problems privately, not in a public issue:

- On GitHub: the repository's **Security** tab → **Report a vulnerability**.

Include what you found, how to reproduce it, and which version or commit you tested. You'll get
an answer within a week. Once a fix is out, we're happy to credit you in the release notes.

## What counts

Anything that lets someone forge or replay a tap, start an action from a tap that wasn't
verified, read or change keys or secrets, reach the admin API from where it shouldn't be
reachable, or make tap.knura.io send a phone somewhere its owner didn't register.

## Supported versions

| Version | Status | Security fixes until |
| --- | --- | --- |
| 1.0 (planned 22 Feb 2027) | Planned | At least 22 Feb 2028 |
| 0.9.0 | Supported | 90 days after 1.0 ships |
| 0.8.0 | Security fixes only | 28 Mar 2027 |
| 0.7.0 and older | End of life | No longer supported |

Until 1.0, the newest release gets every fix and the release before it gets security fixes for
90 days after its replacement ships. From 1.0, Knura 1.x gets security fixes for at least
12 months, always in the newest 1.x release, with no breaking changes until 2.0.

The full chart is at https://docs.knura.io/reference/supported-versions.
