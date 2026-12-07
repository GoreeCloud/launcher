# Competitive objectives

Reviewed December 7, 2026. Current published stable: v0.20.3 (50). Integrated v0.20.5 (52) is the next corrective candidate, not a published release. The prior Build 51 runtime source c2183d4017cf6b17eec2ae3f85ddec056b029d9e passed automated acceptance. Build 52 changes version metadata only and requires exact-build qualification. This repository documents implementation evidence; governing project decisions remain in OpenCloud. No credentials or private operational records are included.

Reference categories: Android's native launcher experience and customization-oriented launchers such as Nova Launcher (inspiration only; this is original Apache-2.0 source, not a fork). No comparative feature audit or superiority claim has been made.

| Objective | Acceptance target | Current gap |
| --- | --- | --- |
| Fast local discovery | Apps first; no persistent configuration footer; offline app matching and clear settings entry | Automated checks passed; physical latency/visual evidence pending |
| Personalization | Preserve pins across 4/5/6 capacity, support page selection and reversible editing | Physical geometry and accessibility review pending |
| Profile separation | Route to exact accessible profile; conceal unavailable app identity; exclude profile keys from portable backup | Synthetic API 34–36 tests passed; device-specific policies and older APIs require more testing |
| Privacy | No account required for launcher; explicit permissions/consent; no automatic query forwarding | Real provider and device policy verification pending |
| Ownership and recovery | Compatible signed update and validated portable layout recovery without data deletion | Production signed migration/physical recovery pending |

Measure actual behavior against these objectives, not feature counts or marketing claims. Any future alternative comparison must identify tested versions and reproducible conditions.
