# Launcher physical-device UI modernization

| Document control | Value |
| --- | --- |
| Internal document revision | rev.9 |
| External document version | 1.0.0 |
| Last edited | 2026-12-12T10:24:33+00:00 |
| Status | Iterative development; physical visual acceptance pending |

Owner-provided Build58 screenshots show actual Home, drawer, Home Editor, shortcut menu, widget picker, search, search settings, general settings and About rendering on Android API37. Preserve the signed Build58 baseline; do not imply successful interaction or retained pre-update data from still images alone. Do not retain private screenshots or installed application inventory in public records.

Authority: GoreeCloud UI Material 3 Expressive Android adoption contract (android/material3-expressive and docs/ANDROID_MATERIAL3_EXPRESSIVE.md in GoreeCloud/gc-ui), existing semantic theme and native Compose Material3 1.5.0. Use 12/18/26/36 shapes, four-unit spacing rhythm, content-first canvas/surface, accessible touch targets, opaque fallback and reduced motion. Current token bridge is not full shared-native SDK adoption; verify that integration independently. Do not add new branding, network calls or permissions.

## Scope and acceptance

| Area | Required modernization | State |
| --- | --- | --- |
| Widget picker | Adaptive browse surface, larger static previews, no duplicate app label, persistent search/close, explicit add and binding, accurate empty/preview states | First implementation |
| Universal Search | Full-width wrapping action rows instead of clipped horizontal strip; preserve existing action routing. Consolidated wrapping typed-search controls and 48dp discovery tabs; broader result hierarchy remains planned | First implementation |
| Context menu | Content-aware size, readable groups, fixed nonoverlapping header and 48dp hit areas; anchored stationary hold and drag regression checks | Implemented first pass; acceptance pending |
| Home/dock | Lighter dock glass, opaque Solid, Home text shadow; preserve legacy geometry. Two-line Home labels and compact dock height deferred pending explicit compatible design | Visual-only refinement; qualification pending |
| Drawer | Adaptive toolbar and wrapping profile navigation; retain existing user density and icon constraints | First implementation; acceptance pending |
| Home Editor | Reduce redundant controls, readable preview and pages, accessible non-drag operations, explicit destructive confirmation | Planned |
| Settings | Continuous sections, clear concise labels, scalable typography, no hidden consent or unsafe defaults | Planned |
| About | Concise version and privacy disclosure, approved identity and accessible links | Planned |

Acceptance: preserve Android widget consent and provider profile handling, static bounded preview loading, local search and no-match recovery; no binding on browse. Validate narrow/landscape and IME viewport, large fonts, TalkBack, light/dark, scroll and focus return. Run existing source contracts, JVM tests, lint, hosted motion and focused acceptance, actual device visual feedback. Do not weaken existing tests or sign/publish a new build until all independent qualification gates pass. No generated images or new artwork.


## Qualification and compact context menu

Exact phase-one PR63 head bca3dbd8fa0cad8804c9dc7ca23d139f1cf6b0c4 completed all eight hosted jobs successfully (verification 48722465647, motion 48722465571, focused 48722465644, upgrade 48722465624). Direct motion log confirms explicit widget add and no-results recovery, stationary hold/release/scroll-stable header, and vertically arranged device action results. Local combined lint passed. Physical visual acceptance remains separate.

Phase two introduces a bounded content-estimated menu viewport: up to 440dp, safe-window height, action/group count and font scale; reserve up to four authorized native shortcuts without sizing on asynchronous results. Keep the fixed header and clipped scrolling viewport, unchanged native shortcut and privacy checks, and 48dp targets. Reduce header padding, artwork size, decorative icon backgrounds and shadow; allow native shortcut labels to wrap. Tests cover small windows, larger type, invalid geometry and bounded sizing. This is a compact first pass, not proof of all font/landscape behavior. Existing motion header/scroll/drag acceptance is retained without relaxation. No user preferences, app layout or release metadata modified.


## Phase three: compact search control hierarchy

Combine the explicit local-file action and result-category filter into one responsive FlowRow above the results. At standard fixture width, both controls occupy one horizontal row; at constrained widths or larger font sizes, controls can wrap rather than clip. Keep the existing query validation, result filtering, explicit folder selection, AI and web consent behavior, settings and close actions. Increase discovery tabs from 44dp to 48dp minimum and permit multiline labels. New hosted motion bounds assertion requires both typed-search actions on one nonoverlapping row at the standard emulator viewport, with results below. Existing application, browser-consent, device-action and profile assertions remain unchanged. No generated images, new dependencies or persistence changes.


## Phase four: Home and dock presentation

Keep intentionally empty cells, page order, icon sizes, dock capacity and pin ordering. Home labels now support two centered lines with reserved height and subtle wallpaper text shadow; HomeLayout allocates 32 scaled dp instead of 24 for labeled rows, keeping the original unlabeled/folder allowance and scroll behavior. DockLayout uses a compact 64dp unlabeled tile and a labeled tile sized to the selected icon plus two scaled lines and padding. The pager and AppTile share the same computed height. Main dock has 26dp corners, 3dp vertical padding, restrained dark translucent tint and a lighter outline; existing Solid style becomes an opaque fallback, Transparent remains unchanged. No preference migration, automatic grid rearrangement, icon resizing or new network permission. The existing drawer two-line labels and fixed icon behavior are retained. JVM tests cover size and font-scale geometry; source contract is explicitly revised to require two lines on Home/dock as well as drawer, with existing icon and layout guarantees preserved. Existing motion tests still require centered and equal dock slots, retained pins and continuous drag. Visual contrast, large fonts, landscape and TalkBack require further physical acceptance.


## Phase five: upgrade regression correction and drawer controls

Phase two (0a1c725) and phase three (492966b) finished all eight hosted checks successfully. Phase four b0dfe22 passed seven of eight jobs; upgrade run 48740671664 job 149831880437 failed at upgrade_smoke.py line 223, "Final update changed shortcut geometry". Earlier rotated upgrade, recovery restoration, and encrypted synthetic configuration assertions passed. The exact final shortcut-bounds assertion stays intact. Private log SHA256 c79d8c70650df26d9fd05fd08358c6435926550ab6f5e7c62de956ac8ae24017.

Restore phase-three HomeLayout row formula and DockLayout heights (68/84dp), vertical dock padding 5dp and legacy one-line Home label behavior. Retain visual-only dock tint, 26dp corners, opaque Solid, Home and dock label shadows. The geometry changes described in phase four above are superseded, not released. Do not change upgrade_smoke.py. New JVM compatibility test checks row/blank geometry across label, icon and font-scale combinations and legacy dock heights. Defer multi-line Home label layout and dock height changes until a deliberate, compatible customization design is independently qualified.

Drawer uses width/font-scale-aware toolbar; reserve five 48dp action targets and 120 scaled dp for title, stack title above wrapping actions when constrained. Profile filters wrap instead of horizontally clipping. Preserve exact action callbacks, category behavior, work/other/standard identity, sorting, search, density and icon sizing. No storage/schema, permission, network or version change. Source contract retains prior one-line Home/two-line drawer semantics and fixed icons, adds legacy geometry and adaptive toolbar checks. Hosted and physical acceptance remain separate. No generated imagery or private screenshot transfers.


## Shared native theme qualification and continuous settings

Exact PR63 9ecf388ab00c9ce97525e7cef4d1f2ff836be3b9 and PR64 137d5aae3bf494d5c3b8c4aa3c88e9eff7394008 completed all eight hosted jobs successfully. Native theme local 197 JVM tests, 38 contracts and lint passed. Offline release graph comparison with signed Build58 source: exact same 99 external Maven coordinates, zero added/removed; project modules app and gc-ui-compose, edges 553 versus 545. Graph SHA256 716aad78d1221c98b09f0a61393faa279e5e987f5107f78d720f2b6acad7167c. This is source graph continuity, not new artifact or vulnerability clearance.

Continuous Launcher Settings and Universal Search Settings remove repetitive high-container cards. Shared accessible section headings, individually lazy-rendered settings rows, explicit button roles, safe empty-search scroll, wrapping SearXNG server controls and credential editor model choices. About retains installed version and all disclosures, adds existing tagline and clearer type hierarchy. Preserve secure credential editor, callbacks, profile identities, opt-in behavior, local data and all strict upgrade geometry tests. Source contract verifies section/accessibility and toggle behavior. Physical visual/TalkBack and hosted acceptance required. Home Editor redesign remains planned. No new dependency, version, signing, generated imagery or installed changes.


## Home Editor presentation

Editor-only preview width capped at 420dp and 82% available width, height fraction .88 instead of .94, less adjacent-page scaling and no scaling in reduced-motion mode. Higher-opacity preview backgrounds, less decorative toolbar chrome, simple glyphs and wrapping footer actions: four columns when width permits, two for narrow or larger-font viewports. Preserve sparse-grid data, preview callbacks, accessible page movement, deletion confirmation, widget checks, normal Home/dock geometry and strict upgrade test. Existing standard-viewport footer alignment motion assertion retained. New JVM geometry tests and source contracts. Wallpaper contrast, narrow/large-font viewport behavior and physical accessibility remain unverified. No generated imagery, external dependencies or version changes.


## Draft Build 59 qualification

Home Editor exact 3d6dd1f local 198 JVM tests, 39 source contracts and lint passed. Settings exact 27ff61b API35 profile job 149931411879 failed due to ADB device offline during reactivation, not a demonstrated app assertion failure. Direct private log digest 155d65519838a02e6ddd677f497b8368a83819ae5de4170ccd0481edca5d979e. Profile reactivation remains unverified for that run. Keep strict runtime acceptance tests unchanged. Previous native integration and corrective modernization revisions passed eight hosted checks each.

Distinct draft version 0.20.12/code59 for consolidation. Reuse existing PR62 inventory tooling at bc1c252290d9415c027cb37b03afc7a6d1476b7c with explicit pinned native GC UI module support and negative integrity tests; no duplicate inventory mechanism. Existing Build58 exact signed artifact remains unchanged. Earlier native graph was used only as a compatibility fixture for the new inventory code; its supplied source label is not an attestation of a fresh export. Final evidence must come from the exact Build59 checkout and hosted unsigned artifact. No main merge, production release, or signing authorized by these changes. Full qualification, actual Build58-to-next-candidate migration and owner-local signing gates remain open.


## Build 59 motion qualification correction — December 12

Exact f275ddb completed seven of eight hosted jobs, including upgrade and all profile APIs 34–36. Motion job 149938208800 failed after successful folder creation/addition/cleanup steps at the final Off detail assertion; hierarchy showed the setting title at the clipped bottom edge without its detail. This supports a viewport visibility hypothesis, not proof of the persisted state at failure. Both On/Off checks now explicitly scroll to the same exact state text and additionally require the matching persisted boolean via the already-admitted disposable emulator's debug preferences. No setting or folder behavior changed, no assertion removed without stronger replacement, no real phone data accessed. Existing strict folder layout, membership, removal and upgrade assertions retained.

Current GC UI main 9ed54a850e84b0ded6dfe03d71efe1db07d65e74 verified: all eight consumed files byte-identical by upstream blob identity. Pin updated; no native source, token or license bytes changed. Fresh exact checkout/unsigned artifact and all hosted checks required before signing. Prior Build59 APK and evidence retained; previous vulnerability results historical, not clearance for new source. Shared-storage-first policy acknowledged; active Git worktree and tool-local verification logs require local POSIX semantics, no new persistent artifact download or relocation in this correction.
