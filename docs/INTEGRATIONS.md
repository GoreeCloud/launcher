# Integrations

| Document control | Value |
| --- | --- |
| Internal document revision | rev.2 |
| External document version | Unassigned |
| Last edited | 2027-01-01T10:05:30+00:00 |

Reviewed December 25, 2026, for the development candidate v0.20.33 (80). The launcher works completely without any connected service. Listed as connected is only what is in the code today.

## Platform and providers

- Android Home role, PackageManager/LauncherApps, UserManager, WallpaperManager, native widgets, document picker and notification listener. Respect Android permissions and lifecycle; no new private-space access. Contacts require explicit Android consent; native shortcuts require launcher host access.
- Web search opens GoreeCloud Search when a server is connected, otherwise Startpage. The query is forwarded only by an explicit tap.
- Optional OpenRouter AI: configured in separate Universal Search Settings/credential editor, device-local encrypted storage when requested, explicit consent for questions and web-assisted actions. No provider credentials in backups; no live paid requests in synthetic CI. Actual provider qualification remains separate.

## Mandatory integrated platform systems

| System | Current implementation / boundary |
| --- | --- |
| GoreeCloud UI | Built in: its colors, components and glyphs from a [pinned version](PROVENANCE.md), and the approved launcher icon |
| GoreeShield | Local-first privacy controls, opt-in history and source access, consent and backup exclusions; full formal integration unqualified |
| Wardveil | Scoped Android permissions, PIN scope limitation, signed release gates and protected custody requirements; full formal integration unqualified |
| GoreeCloud Mesh | Planned scoped integration; no live contract qualification claimed |
| GoreeCloud Identity | No account needed for local launcher; authenticated integration requirements remain planned |
| Open Sync | Not connected. Work data and Personal data are stored apart, so that Work can stay out of it later |

GitHub hosts the source, checks and releases. See the pull request for the checks on each revision. Project records and tasks stay in GoreeCloud Drive.


## Web search settings
Founder decision, December 22, 2026: web searches use GoreeCloud Search through a server the user connects, and Startpage until one is connected. The action is on by default, can be turned off, and opens the browser with the query only when tapped. No server is preset or suggested. This supersedes the December 21 user-entered SearXNG decision. A connected server must handle `/search?q=` over HTTPS.

## Universal Search routing qualification — candidate

The keyboard Search key opens the first matching app when app search is enabled. With no app match, it hides the keyboard and leaves the results on screen. To search the web, activate the row that names the provider.

Startpage is offered only when the user has no configured GoreeCloud Search server. An invalid saved origin must be repaired or deliberately cleared. The existing explicit web action rechecks enabled state and provider identity before launching; no fallback on a configured destination error. Connected providers still require qualified adapters and per-query consent. Candidate changes await Android qualification; no live integration acceptance is claimed.
