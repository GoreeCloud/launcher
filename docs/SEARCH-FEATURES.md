# Native Universal Search feature audit

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| Last edited | 2026-12-27T07:07:16+00:00 |

2026-12-12 — public feature references, not inspection or reuse of proprietary implementation:
- https://novalauncher.com/beta/long/ — compact app rows, instant results, copy actions, suggestion tabs.
- https://novalauncher.com/nova-8-1/ — search and usage-based recommendations.
- https://novalauncher.com/sesame/ — broader search and third-party shortcut integration.
- https://play.google.com/store/apps/details?id=com.teslacoilsw.launcher — micro results including calculations, conversions, package tracking.
- https://www.androidauthority.com/nova-launcher-885296/ — contextual search actions and existing capabilities.

## Native baseline
Launcher already implements visible app ranking, typo tolerance, Frequent/Recent/New-Updated suggestions, opt-in contacts access, Android native shortcuts, explicit local-file search, arithmetic, device actions, web search through a connected GoreeCloud Search server or Startpage and consent-controlled OpenRouter. Existing behavior remains separate from drawer-only app search.

## Implemented in Build 60
- Offline bounded decimal conversion with explicit source and target units: length, mass, time, volume, temperature and byte storage. Examples: 1 km to m; 32 F to C; 1 GiB to MiB. Use US gallon/cup explicitly; distinguish decimal and binary byte units. Unknown dimensions, ambiguous bit notation, invalid quantities and currency conversions return no instant result. Precision DECIMAL64; rounded when required.
- Copy instant result with a deliberate button tap; no automatic clipboard writes.
- Independent unit conversion setting, enabled by default.
- Optional single-row typed-app presentation (off by default), with show-all/fewer controls. Expansion resets on query change. Existing suggestion limits and app visibility remain intact.
- Optional automatic keyboard opening (on by default), preserves manual query access.
- Validated portable settings; no query history storage, network requests, new permissions, dependency, ads, third-party indexing SDK or default search provider changes.

## Deferred
Live exchange rates, package tracking, calendar content, provider-specific deep integrations and additional service shortcuts require approved scoped service and consent designs. No arbitrary cross-app scraping, unverified deep links, background query uploads, or implied provider authorization. Comprehensive Nova parity and physical device acceptance are not established.

## Universal Search regression candidate

Nonempty local app queries now have a stable final identity tie-break after existing relevance and permitted usage scores; empty-query ordering is unchanged. The candidate distinguishes no server from an invalid saved address. Web routing requires a deliberate action, enabled search, valid or absent configuration and the same destination shown to the user; repair or explicitly clear invalid addresses. The connected-search contract requires exact admitted-result membership. No new permission, dependency, indexing or provider integration; full Android CI and runtime acceptance are pending.
