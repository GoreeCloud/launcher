# Roadmap

Reviewed December 7, 2026. Current published stable: v0.20.3 (50). Integrated v0.20.5 (52) is the next corrective candidate, not a published release. The prior Build 51 runtime source c2183d4017cf6b17eec2ae3f85ddec056b029d9e passed automated acceptance. Build 52 changes version metadata only and requires exact-build qualification. This repository documents implementation evidence; governing project decisions remain in OpenCloud. No credentials or private operational records are included.

| Milestone | Status / gate |
| --- | --- |
| Stable 0.20.3 | Published; retain compatible update/recovery path |
| Integrated 0.20.5 (52) | Corrective candidate; prior Build 51 runtime qualified, exact new build acceptance pending |
| Documentation | Standard set introduced and verified in preceding documentation revision; default-branch readback pending |
| Protected source | Review and merge through branch protection; exact final source/build verification |
| Signing and upgrade | Original identity recovery verified separately; permanent authorized signer enrollment and actual signed artifact validation outstanding |
| Physical qualification | Verify Home, search, dock, profiles, wallpaper, badge consent, recovery and visual fidelity |
| Distribution | Signed approved release with checksum/notes and independently verified OpenCloud export; no automatic installation |
| Future incremental work | Prioritize documented gaps after scoped release acceptance |

[Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed.

The numeric candidate version is not a Stable designation. Existing release gates remain binding. See [release and visual effects](release-and-visual-effects.md).
