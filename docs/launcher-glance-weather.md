# Launcher Glance weather — Build 63 candidate

| Document control | Value |
| --- | --- |
| Internal document revision | rev.2 |
| Last edited | 2026-12-13T03:19:41+00:00 |
| Status | Implemented candidate; live provider and physical acceptance pending |
| Scope | Android Launcher date/time and weather companion |

Weather is visible by default. A fresh installation has no weather origin, coordinates, consent, or network request. Long-press At a glance, choose Weather settings, enter an operator-selected HTTPS Open-Meteo-compatible origin and approximate city coordinates, choose units, and explicitly Save. Coordinate input is rounded to 0.1 degrees before being stored or sent; no device location permission, background location, automatic IP geolocation, hard-coded service or fallback is used. Disable and forget removes the device-local settings and cached reading. Portable layout backups exclude all weather configuration keys.

The client requests current temperature, weather code, daylight and Unix time from the documented /v1/forecast interface. The response is limited to 32 KiB; TLS uses platform trust, redirects are disabled, timeouts are bounded, timestamps, units and numeric values are checked, and invalid/unavailable data is not invented. Foreground-only requests are throttled in activity memory; no location or forecast history is persisted. A single bounded request worker accepts no backlog; leaving the visible resumed Home or revoking configuration cancels the coroutine and requests transport disconnect off the UI thread. A 20-second caller deadline, connect/read timeouts and cooperative response checks bound the client; platform DNS/TLS/stream interruption remains best effort, and already transmitted data cannot be recalled. The chosen provider sees approximate coordinates and the request's network metadata. No provider is deployed or assumed by this feature.

Protocol and attribution: [Open-Meteo documentation](https://open-meteo.com/en/docs), [self-hosting guide](https://github.com/open-meteo/open-meteo/blob/main/docs/getting-started.md). The client independently uses the documented protocol without importing server implementation. Provider/data license and operational admission must be verified before deployment; the settings UI credits Open-Meteo.

Acceptance: default display without network; explicit valid configuration and coarse coordinate disclosure; genuine current data and units; malformed, stale, unavailable and redirect rejection; disable/forget; no backup export of coordinates; no requests in Search Only or while stopped; physical layout, readability and accessibility. Offline unit fixtures exercise configuration, parsing and memory cache; live provider behavior and physical rendering require additional verification.
