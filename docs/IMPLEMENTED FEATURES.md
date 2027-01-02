# Implemented features

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | Unassigned |
| Last edited | 2027-01-02T01:16:19+00:00 |

Reviewed January 1, 2027. Current published stable: v0.20.3 (50). v0.20.36 (83) is the development candidate, not a published release. Earlier candidates since v0.20.18 (65) are integrated on main; the signed ones were signed for migration qualification only, and v0.20.28 (75) was never distributed because its icon was replaced. [Changelogs](CHANGELOGS.md) has each one. Exact-revision hosted checks, compatible signing and physical-device qualification remain required before release. This repository documents implementation evidence; governing project decisions remain in GoreeCloud Drive. No credentials or private operational records are included.

Android 8/API 26 minimum; Kotlin and Jetpack Compose. Target SDK 35; native Home role. The candidate's automated profile matrix covers API 34, 35 and 36, not every supported device.

| Area | Implemented scope |
| --- | --- |
| Workspace | Configurable grid, multiple pages, app/folder management, default page and page names, local edit lock |
| Icons from other apps | A question before each icon, first free place or a chosen page, own profile only, follows its app, removed without a trace; not in layout files |
| Dock | Configurable capacity and pages, occupied-slot sizing, icon size/labels, draft editing and appearance |
| Drawer and discovery | Local search, labels/categories, favorites, hidden-app filtering, accessible related-profile tabs |
| Work profiles | Explicit device-local related-profile pins; managed Work on API 35+, neutral Other on older versions; unavailable placeholder and removal; exact profile launch |
| Setup and tips | Eight steps that save only at the end; then tips on the real screen that end with the real gesture, once, and can be seen again |
| Universal Search | App-first panel, app suggestions/filtering, configurable local sources, explicit browser/AI result actions, separate settings and protected credential editor |
| Privacy and recovery | Independent opt-in local histories, strict portable layout validation, related-profile identities and credentials excluded; PIN is launcher-only |
| Start guard | Counts failed starts in a row, only crashes and hangs on Android 11 and later; an unfinished start on older versions. A start that works, or a new build, clears the count. Nothing is shown yet: the Rescue Mode screen is planned |
| Folders | User folders with member drag, removal and cross-folder transfer; default live folders movable between pages; ten surface styles with bounded opacity |
| Glance weather | Off the network until explicit consent and Android approximate-location permission; fixed Open-Meteo provider, 0.1-degree rounding, memory-only cache |
| Widgets and notifications | Native widget binding and explicit listener grant; badge styles, profile-scoped counts |

Evidence: [Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed for the historical Build 51 baseline; candidate evidence is recorded on its pull request.

Limitations: synthetic profile and upgrade tests do not prove personal-device behavior or production signer compatibility. Real provider/budget behavior, physical visual/performance acceptance, broader widget/provider compatibility and complete MIPS integration remain outstanding. See [release gates](release-and-visual-effects.md).
