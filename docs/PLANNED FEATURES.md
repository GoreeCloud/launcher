# Planned features

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | Unassigned |
| Last edited | 2027-01-02T01:16:19+00:00 |

Reviewed January 1, 2027. Current published stable: v0.20.3 (50). v0.20.36 (83) is the development candidate, not a published release. Earlier candidates since v0.20.18 (65) are integrated on main; the signed ones were signed for migration qualification only, and v0.20.28 (75) was never distributed because its icon was replaced. [Changelogs](CHANGELOGS.md) has each one. Exact-revision hosted checks, compatible signing and physical-device qualification remain required before release. This repository documents implementation evidence; governing project decisions remain in GoreeCloud Drive. No credentials or private operational records are included.

## Release-blocking priorities

1. Qualify protected source and approved original signing identity; independently verify final signed artifact and compatible update path. Preserve the existing installation and layout. No signer substitution or automatic uninstall.
2. Verify physical Home role persistence, dock geometry, app-first search with keyboard, wallpaper application, notification consent/revocation, profile availability and recovery. Capture evidence against the actual candidate.
3. Review final dependency notices, asset rights and exact release provenance; publish only after all applicable gates pass.

## Next foundation

- **Rescue Mode:** after three failed starts, a simple home with every layout and setting kept, and ways back to the normal home. The start guard that notices this exists; the screen does not. Acceptance: no data lost, usable with a screen reader, and left only by the person's choice or a start that works.

## Deferred development

- Broader widget/provider compatibility and constraints; measure real-device performance and accessibility.
- Search keyboard navigation and additional local sources, only after privacy and permission review. Explicit external query routing only; no automatic indexing of protected content.
- Further integration with GoreeCloud UI, Mesh, Identity, GoreeShield and Wardveil under verified scoped contracts. No claim of operational integration until accepted.
- Consider real blur only for permitted content and supported devices, preserving contrast and a translucent fallback.

Acceptance for each feature requires actual behavior, permissions/denial, regression coverage and physical evidence where applicable. Do not expand frozen release scope to deliver these plans. See [search roadmap](universal-search-roadmap.md) and [visual qualification](release-and-visual-effects.md).
