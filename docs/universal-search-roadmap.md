# Universal Search — proposed product roadmap

**Founder direction, December 1, 2026:** Universal Search is independent of the app drawer and activated only by home swipe-down. Drawer search starts hidden and is an app-only filter; home search bars and other activation methods are retired. Pull-down is default; Windowed and Immersive may be selected for the same gesture. Earlier roadmap activation descriptions are superseded by this rule.

Status: phase 1 runtime-qualified in 0.12.0-dev; phase 2 preview in 0.13.0-dev adds Drawer, Windowed and Immersive modes plus opt-in top/above-dock home search bars. Phase 2 runtime acceptance pending. Local ranked visible-app search, bounded decimal arithmetic, allowlisted device actions and existing gesture activation implemented. Keyboard navigation, conversions, history controls, persistent/minimal presentation, integrations and other requirements remain planned. The founder's specification describes a single intelligent search and quick-action interface with windowed, immersive, drawer, persistent and minimal presentation modes.

1. Local foundation: reuse existing application discovery/search, ranking, favorites and explicit local usage consent; add package-name and fuzzy matching, keyboard navigation, configurable activation and settings. Local calculation, conversions and safe device settings actions; no network permission needed.
2. Android integration: supported launcher shortcuts/deep links, opt-in contact access, user-selected document access, provider-specific calendar and other content APIs. Preserve hidden-app exclusions by default; explicit inclusion control. Do not promise inaccessible app-private data.
3. External providers: explicit query forwarding to GoreeCloud Search, or Startpage when no server is connected, in a browser, opt-in authorized service integrations via Mesh, including OpenCloud as GoreeCloud storage authority. Online suggestions, live weather/FX/tracking, translations and AI require separate consent and verified provider availability.
4. Presentation and personalization: categorized interactive cards, search modes and configurable gestures/keyboard entry, accessible typography, theme and motion, category controls, pinned actions, optional history with deletion and private mode. Extend only after device acceptance.

Security gates: GoreeShield governs consent, minimization, exclusions, retention and deletion; Wardveil governs safe actions and threat protection; Mesh coordinates authorized integrations; GoreeCloud UI governs components and accessibility; GoreeCloud Identity applies to authenticated integrations. Never index protected content without explicit permission. No arbitrary command execution, silent data uploads, broad storage or contacts grants by default. Keep third-party actions user-confirmed where necessary.

Acceptance: local search works offline; hidden/excluded content stays excluded; no unintended external requests; permission denial is graceful; actions resolve safely; tests cover accessibility, privacy and runtime behavior. Current release fixes widget/editor usability first. The broader search specification is not yet implemented.

## Optional AI preview (v0.14.0)

Use an explicit per-question consent gate, not live search-as-you-type inference. Session-only HTTPS endpoint/token/model for GoreeCloud AI, local Ollama only with cloud consent false; fixed OpenRouter HTTPS chat endpoint, model/API key and data collection denied. No automatic fallbacks, provider credentials or prompt history in backups, app catalog or stored PIN transmission. Answers are plain text, not executable actions. Network permission is required for these opt-in requests; no live credentials or provider requests in automated tests. GoreeCloud AI deployment and both providers require actual endpoint/model qualification.

## Compact profile-aware search (v0.15.0)

Founder reference: floating rounded home-only swipe-down panel, compact search field, Frequent / Recent / New/Updated, fixed app grid and top-left profile badges. Implemented device-local component + profile serial identities; Android LauncherApps profile enumeration and exact launch, no hidden-profile permission. Android 15+ uses confirmed managed type for Work; older non-current profiles have a generic badge plus native badging. Exclude quiet/locked/inaccessible profiles and conservatively exclude hidden packages from other profiles. Personal install/update timestamps and accessible profile install times only. Optional local launch history is separate from query history and not portable. Prior drawer search, calculator, actions, and opt-in AI behavior retained. Real managed-profile testing uses an isolated emulator fixture and remains a qualification gate.

## Founder direction: OpenRouter and native search v0.18.0
OpenRouter supersedes the earlier GoreeCloud AI provider route. Default-enabled local sources are individually configurable; contacts require Android consent and shortcuts require native host access. Browser search is explicit, not automatic. Native shortcut search and app-menu actions exclude hidden/locked packages and are current-profile only. No Sesame/Branch or automatic third-party query transfer.

## OpenRouter persistence and web answers v0.18.1
Optional encrypted device-local credentials, explicit current-key budget lookup, Auto/custom model ID, separate Ask AI and Ask with web consent. Web search uses documented server tool, max_results 3 and step-count stop condition; show only validated HTTPS citation annotations. Do not call provider for synthetic tests. Key limits are administered in OpenRouter; local app displays returned usage and remaining limit, not a hard local spending guarantee.

## Owner directive — Brave-only browser search (2026-12-02)
Use Brave Search exclusively for browser search until GoreeCloud Search is stable and accepted. No alternative engines, custom search URLs or fallback routing. Preserve local search toggles and independent optional OpenRouter AI; web-assisted AI remains a separate consented service, not a browser engine choice.


## Current owner directive — December 7, 2026
Founder decision, December 22, 2026: web searches use GoreeCloud Search through a server the user connects, and Startpage until one is connected. The action is on by default, can be turned off, and opens the browser with the query only when tapped. No server is preset or suggested. This supersedes the December 21 user-entered SearXNG decision. GoreeCloud Search has no public server yet, so a connected address must answer `/search?q=` over HTTPS.
