# Roadmap

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | Unassigned |
| Last edited | 2027-01-02T01:16:19+00:00 |

Reviewed January 1, 2027. Current published stable: v0.20.3 (50). v0.20.36 (83) is the development candidate, not a published release. Earlier candidates since v0.20.18 (65) are integrated on main; the signed ones were signed for migration qualification only, and v0.20.28 (75) was never distributed because its icon was replaced. [Changelogs](CHANGELOGS.md) has each one. Exact-revision hosted checks, compatible signing and physical-device qualification remain required before release. This repository documents implementation evidence; governing project decisions remain in GoreeCloud Drive. No credentials or private operational records are included.

| Milestone | Status / gate |
| --- | --- |
| Stable 0.20.3 | Published; retain compatible update/recovery path |
| Integrated 0.20.18 (65) | Merged on main; signed for migration qualification only, not published; founder device feedback received |
| Candidate 0.20.33 (80) | Tips on the real screen, icons that other apps ask to add to Home, new wallpapers made for the launcher, placing an own photo, two Android widgets, new official app icon, Universal Search results and choices, settings by home, new setup, GoreeCloud Glance, next Work meeting, Work Brief and Glance styles, a wallpaper for each home, closer icon lines, separate Personal and Work homes, compact menus and search, frosted glass menus, pop-ups and Universal Search, free Home placement, widgets, folders, weather scenes, search stability, dock, navigation, menu, settings, layout picker and weather corrections from device feedback; exact-revision hosted checks, signing and physical acceptance required |
| Candidate 0.20.36 (83) | Reset to my setup, Earlier versions, animations of its own, icon masking, three Work widgets, search bar in the app drawer, beach and earth wallpapers; merged on main after nine hosted checks; signing and physical acceptance required |
| Rescue Mode | Start guard first, then the approved screen, before Homes are built |
| Documentation | Standard set introduced and verified in preceding documentation revision; default-branch readback pending |
| Protected source | Review and merge through branch protection; exact final source/build verification |
| Signing and upgrade | Original identity recovery verified separately; permanent authorized signer enrollment and actual signed artifact validation outstanding |
| Physical qualification | Verify Home, search, dock, profiles, wallpaper, badge consent, recovery and visual fidelity |
| Distribution | Signed approved release with checksum/notes and independently verified GoreeCloud Drive export; no automatic installation |
| Future incremental work | Prioritize documented gaps after scoped release acceptance |

[Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed for the historical Build 51 baseline; these links are not evidence for the current candidate.

The numeric candidate version is not a Stable designation. Existing release gates remain binding. See [release and visual effects](release-and-visual-effects.md).
