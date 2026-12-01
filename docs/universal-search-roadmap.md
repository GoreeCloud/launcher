# Universal Search — proposed product roadmap

Status: requirements captured; not a claim of implemented capabilities. The founder's specification describes a single intelligent search and quick-action interface with windowed, immersive, drawer, persistent and minimal presentation modes.

1. Local foundation: reuse existing application discovery/search, ranking, favorites and explicit local usage consent; add package-name and fuzzy matching, keyboard navigation, configurable activation and settings. Local calculation, conversions and safe device settings actions; no network permission needed.
2. Android integration: supported launcher shortcuts/deep links, opt-in contact access, user-selected document access, provider-specific calendar and other content APIs. Preserve hidden-app exclusions by default; explicit inclusion control. Do not promise inaccessible app-private data.
3. External providers: explicit query forwarding to chosen browser/search engine, opt-in authorized service integrations via Mesh, including OpenCloud as GoreeCloud storage authority. Online suggestions, live weather/FX/tracking, translations and AI require separate consent and verified provider availability.
4. Presentation and personalization: categorized interactive cards, search modes and configurable gestures/keyboard entry, accessible typography, theme and motion, category controls, pinned actions, optional history with deletion and private mode. Extend only after device acceptance.

Security gates: GoreeShield governs consent, minimization, exclusions, retention and deletion; Wardveil governs safe actions and threat protection; Mesh coordinates authorized integrations; GoreeCloud UI governs components and accessibility; GoreeCloud Identity applies to authenticated integrations. Never index protected content without explicit permission. No arbitrary command execution, silent data uploads, broad storage or contacts grants by default. Keep third-party actions user-confirmed where necessary.

Acceptance: local search works offline; hidden/excluded content stays excluded; no unintended external requests; permission denial is graceful; actions resolve safely; tests cover accessibility, privacy and runtime behavior. Current release fixes widget/editor usability first. The broader search specification is not yet implemented.
