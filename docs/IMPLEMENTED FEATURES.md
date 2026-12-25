# Implemented features

Reviewed December 25, 2026. Current published stable: v0.20.3 (50). v0.20.31 (78) is the development candidate, not a published release; v0.20.30 (77) and v0.20.29 (76) are integrated on main and signed for migration qualification only; v0.20.28 (75) is integrated on main and was signed but not distributed, because its icon was replaced; v0.20.27 (74) is integrated on main and signed for migration qualification only; v0.20.26 (73) is integrated on main and signed for migration qualification only; v0.20.22 (69) is integrated on main and signed for migration qualification only; v0.20.21 (68) is integrated on main and signed for migration qualification only; v0.20.20 (67) is integrated on main and signed for migration qualification only; v0.20.18 (65) is integrated on main and signed for migration qualification only. Exact-revision hosted checks, compatible signing and physical-device qualification remain required before release. This repository documents implementation evidence; governing project decisions remain in OpenCloud. No credentials or private operational records are included.

Android 8/API 26 minimum; Kotlin and Jetpack Compose. Target SDK 35; native Home role. The candidate's automated profile matrix covers API 34, 35 and 36, not every supported device.

| Area | Implemented scope |
| --- | --- |
| Workspace | Configurable grid, multiple pages, app/folder management, default page and page names, local edit lock |
| Dock | Configurable capacity and pages, occupied-slot sizing, icon size/labels, draft editing and appearance |
| Drawer and discovery | Local search, labels/categories, favorites, hidden-app filtering, accessible related-profile tabs |
| Work profiles | Explicit device-local related-profile pins; managed Work on API 35+, neutral Other on older versions; unavailable placeholder and removal; exact profile launch |
| Onboarding | Dock capacity, explicit wallpaper selection/application, Android Home-role chooser |
| Universal Search | App-first panel, app suggestions/filtering, configurable local sources, explicit browser/AI result actions, separate settings and protected credential editor |
| Privacy and recovery | Independent opt-in local histories, strict portable layout validation, related-profile identities and credentials excluded; PIN is launcher-only |
| Folders | User folders with member drag, removal and cross-folder transfer; default live folders movable between pages; ten surface styles with bounded opacity |
| Glance weather | Off the network until explicit consent and Android approximate-location permission; fixed Open-Meteo provider, 0.1-degree rounding, memory-only cache |
| Widgets and notifications | Native widget binding and explicit listener grant; badge styles, profile-scoped counts |

Evidence: [Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed for the historical Build 51 baseline; candidate evidence is recorded on its pull request.

Limitations: synthetic profile and upgrade tests do not prove personal-device behavior or production signer compatibility. Real provider/budget behavior, physical visual/performance acceptance, broader widget/provider compatibility and complete MIPS integration remain outstanding. See [release gates](release-and-visual-effects.md).
