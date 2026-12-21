# Integrations

Reviewed December 7, 2026. Current published stable: v0.20.3 (50). Integrated v0.20.5 (52) is the next corrective candidate, not a published release. The prior Build 51 runtime source c2183d4017cf6b17eec2ae3f85ddec056b029d9e passed automated acceptance. Build 52 changes version metadata only and requires exact-build qualification. This repository documents implementation evidence; governing project decisions remain in OpenCloud. No credentials or private operational records are included.

## Platform and providers

- Android Home role, PackageManager/LauncherApps, UserManager, WallpaperManager, native widgets, document picker and notification listener. Respect Android permissions and lifecycle; no new private-space access. Contacts require explicit Android consent; native shortcuts require launcher host access.
- SearXNG is the sole browser provider until stable GoreeCloud Search is accepted. Explicit user action forwards the query; no silent fallback.
- Optional OpenRouter AI: configured in separate Universal Search Settings/credential editor, device-local encrypted storage when requested, explicit consent for questions and web-assisted actions. No provider credentials in backups; no live paid requests in synthetic CI. Actual provider qualification remains separate.

## Mandatory integrated platform systems

| System | Current implementation / boundary |
| --- | --- |
| GoreeCloud UI | Token subset pinned in [provenance](PROVENANCE.md); native compact UI, approved Focus Grid artwork per README; visual acceptance pending |
| GoreeShield | Local-first privacy controls, opt-in history and source access, consent and backup exclusions; full formal integration unqualified |
| Wardveil | Scoped Android permissions, PIN scope limitation, signed release gates and protected custody requirements; full formal integration unqualified |
| GoreeCloud Mesh | Planned scoped integration; no live contract qualification claimed |
| GoreeCloud Identity | No account needed for local launcher; authenticated integration requirements remain planned |

GitHub is source/CI/release authority, OpenCloud is governing documentation and artifact authority, Vikunja is task authority and Plane is project authority. No secret material in repository documents. Evidence: [Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed.


## Current owner directive — December 7, 2026
SearXNG is the sole conventional web-search provider type until qualified stable GoreeCloud Search replaces it. Founder decision, December 21, 2026: users must enter their own HTTPS SearXNG server. No server is preset or suggested, and web search stays off until a server is saved and web search is separately enabled. Earlier Brave-only and fixed-instance guidance is superseded. No alternate search engine, arbitrary URL template or automatic fallback. OpenRouter is the sole alternative AI knowledge and explicitly confirmed AI-web tool until stable GoreeCloud AI permanently replaces it. Knowledge-only requests require data-collection-denied/ZDR routing and required parameters; no weaker retry. Web-tool processing has separate terms. Free routing is optional; availability and costs vary. Returned model/provider/token/cost metadata displayed only when supplied. No automatic transmission of local catalog, contacts, files or history. No new credential access or live AI calls. Local and connected-provider search remain unaffected. Historical migration identifiers are not selectable providers.
