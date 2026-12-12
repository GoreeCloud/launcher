# Integrations

Reviewed December 12, 2026. The last recorded published Stable release is v0.20.3 (50). Build 59 (0.20.12), exact source 148299521d9b45b81c519342c3e380cab697fb52, passed eight hosted checks in draft PR #65. It is a hosted-qualified development candidate, not a published or signed release. Independent review, protected integration, signing and physical acceptance remain open. Governing project decisions remain in OpenCloud; no private operational records or credentials belong in this public repository.

## Platform and providers

- Android Home role, PackageManager/LauncherApps, UserManager, WallpaperManager, native widgets, document picker and notification listener. Respect Android permissions and lifecycle; no new private-space access. Contacts require explicit Android consent; native shortcuts require launcher host access.
- SearXNG is the sole browser provider until stable GoreeCloud Search is accepted. Explicit user action forwards the query; no silent fallback.
- Optional OpenRouter AI: configured in separate Universal Search Settings/credential editor, device-local encrypted storage when requested, explicit consent for questions and web-assisted actions. No provider credentials in backups; no live paid requests in synthetic CI. Actual provider qualification remains separate.

## Mandatory integrated platform systems

| System | Current implementation / boundary |
| --- | --- |
| GoreeCloud UI | Applicable: pinned canonical tokens and upstream native Compose theme integrated; [provenance](PROVENANCE.md). Native hosted checks passed; representative physical visual/accessibility acceptance pending. |
| GoreeCloud Mesh | Applicable to connected provider orchestration; local contract only, live scoped integration and acceptance pending. |
| GoreeCloud Identity | Applicable to future authenticated integrations; local Home functions require no account. Approved account/session integration pending. |
| Open Sync | Applicable to optional cloud application-state synchronization, distinct from file transfer. Scoped account datasets, conflict handling and recovery integration pending. |
| Wardveil | Applicable: local permission, PIN scope and signed-release safeguards; formal platform integration and full security acceptance pending. |
| GoreeShield | Applicable: local privacy controls, opt-in history/source access, consent and backup exclusions; formal platform integration pending. |

All six systems require applicable integration and verification before Anchor eligibility. No full MIPS compliance is claimed. GitHub owns source/CI evidence, OpenCloud owns canonical documentation and artifacts, and Plane is the sole active task and project authority. Build 59 evidence: [Android verification](https://github.com/GoreeCloud/launcher/actions/runs/48963518715), [motion](https://github.com/GoreeCloud/launcher/actions/runs/48963518732), [upgrade](https://github.com/GoreeCloud/launcher/actions/runs/48963518654), [PR #65](https://github.com/GoreeCloud/launcher/pull/65). Historical qualification evidence remains in repository history.


## Current owner directive — December 7, 2026
SearXNG at `https://searxng.goreecloud.com/` is the sole conventional web-search provider until qualified stable GoreeCloud Search replaces it. Earlier Brave-only guidance is superseded. No alternate search engine, custom URL or automatic fallback. Authorized private DNS/Mesh access required. OpenRouter is the sole alternative AI knowledge and explicitly confirmed AI-web tool until stable GoreeCloud AI permanently replaces it. Knowledge-only requests require data-collection-denied/ZDR routing and required parameters; no weaker retry. Web-tool processing has separate terms. Free routing is optional; availability and costs vary. Returned model/provider/token/cost metadata displayed only when supplied. No automatic transmission of local catalog, contacts, files or history. No new credential access or live AI calls. Local and connected-provider search remain unaffected. Historical migration identifiers are not selectable providers.
