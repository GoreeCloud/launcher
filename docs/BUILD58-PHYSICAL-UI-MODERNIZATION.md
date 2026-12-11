# Launcher physical-device UI modernization

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-11T05:37:28+00:00 |
| Status | Iterative development; physical visual acceptance pending |

Owner-provided Build58 screenshots show actual Home, drawer, Home Editor, shortcut menu, widget picker, search, search settings, general settings and About rendering on Android API37. Preserve the signed Build58 baseline; do not imply successful interaction or retained pre-update data from still images alone. Do not retain private screenshots or installed application inventory in public records.

Authority: GoreeCloud UI Material 3 Expressive Android adoption contract (android/material3-expressive and docs/ANDROID_MATERIAL3_EXPRESSIVE.md in GoreeCloud/gc-ui), existing semantic theme and native Compose Material3 1.5.0. Use 12/18/26/36 shapes, four-unit spacing rhythm, content-first canvas/surface, accessible touch targets, opaque fallback and reduced motion. Current token bridge is not full shared-native SDK adoption; verify that integration independently. Do not add new branding, network calls or permissions.

## Scope and acceptance

| Area | Required modernization | State |
| --- | --- | --- |
| Widget picker | Adaptive browse surface, larger static previews, no duplicate app label, persistent search/close, explicit add and binding, accurate empty/preview states | First implementation |
| Universal Search | Full-width wrapping action rows instead of clipped horizontal strip; preserve existing action routing. Compact result hierarchy and consolidated controls remain planned | First implementation |
| Context menu | Content-aware size, readable groups, fixed nonoverlapping header and 48dp hit areas; anchored stationary hold and drag regression checks | Planned |
| Home/dock | Better balance and configurable density, wallpaper contrast, readable labels, lighter existing glass; never rearrange sparse user grid automatically | Planned |
| Drawer | Responsive density, text scale, accessible toolbar and profile selection, improve labels without hiding identities | Planned |
| Home Editor | Reduce redundant controls, readable preview and pages, accessible non-drag operations, explicit destructive confirmation | Planned |
| Settings | Continuous sections, clear concise labels, scalable typography, no hidden consent or unsafe defaults | Planned |
| About | Concise version and privacy disclosure, approved identity and accessible links | Planned |

Acceptance: preserve Android widget consent and provider profile handling, static bounded preview loading, local search and no-match recovery; no binding on browse. Validate narrow/landscape and IME viewport, large fonts, TalkBack, light/dark, scroll and focus return. Run existing source contracts, JVM tests, lint, hosted motion and focused acceptance, actual device visual feedback. Do not weaken existing tests or sign/publish a new build until all independent qualification gates pass. No generated images or new artwork.
