# GoreeCloud Launcher

**Internal document revision:** rev.2  
**Last edited:** 2026-12-21T14:40:00-06:00

A native, privacy-first Android home-screen replacement inspired by Nova Launcher customization. Original Apache-2.0 source, not a Nova fork. Android 8+; no backend required.

## Current status
- **Published stable:** v0.20.3 (Build 50).
- **Integrated on main:** v0.20.18 (Build 65), signed for migration testing only, not a published release.
- **Development candidate:** v0.20.22 (Build 69). Frosted glass menus, pop-ups and Universal Search, free Home placement, widgets, folders, weather, search, dock, navigation area, menu, settings, layout picker and weather corrections; see the [changelog](docs/CHANGELOGS.md). Exact-revision checks, compatible signing and physical-device acceptance are required before release. Current candidates cannot update an installed v0.20.3 in place because the signing certificates differ; see [moving from v0.20.3](docs/MIGRATING-FROM-0.20.3.md).

## v0.20.5 — Build 52 (historical)
This historical incremental update included:
- Configurable 4/5/6-app dock capacity, centered occupied slots, preserved pins, draft dock management, appearance and settings search.
- Optional explicit wallpaper selection and application during onboarding, retained layout and Android Home role consent.
- Personal and accessible related-profile drawer tabs, correct-profile launch, explicit device-local home pins, and profile lifecycle refresh. Android 15+ identifies managed Work profiles; older accessible related profiles are labeled Other. Portable layout backups exclude related-profile identities; no private-space permission.
- Immediate context menu and drag-ready notice on long press; movement dismisses the menu, stationary release retains normal menu actions.
- Successful home, dock, drawer and Universal Search launches use shared local event recording, with independent existing history consent.
- Startup refresh deduplication and loading/error states; measured physical cold-start and screenshot acceptance still required.

- App-first Universal Search: no persistent AI configuration footer; AI controls reside in Universal Search Settings. Query-specific results and existing consent controls remain available.
- Device-local workspace edit lock, home-page names and default page, independent dock icon size/labels, and enhanced local app matching.

Historical notes below describe earlier revisions, not the current release state.

**Make home your own.**

Current repository documentation: [changelog](docs/CHANGELOGS.md), [implemented features](docs/IMPLEMENTED%20FEATURES.md), [planned features](docs/PLANNED%20FEATURES.md), [roadmap](docs/ROADMAP.md), [competitive objectives](docs/COMPETITIVE-OBJECTIVES.md), [integrations](docs/INTEGRATIONS.md).

## Development preview 0.15.0
- Kotlin and Jetpack Compose primary UI with GoreeCloud UI token-derived surfaces and non-purple blue info accent.
- Android HOME role, system wallpaper, minimal home workspace and translucent dock.
- Two home screens by default (the second empty of shortcuts and widgets, shared dock retained), up to eight swipeable pages; long-press blank workspace to open Home Editor with centered preview and side previews; swipe to select, move left/right, add or confirm deletion (remove widgets first), pin apps to the current page, transfer apps or folders between pages.
- Enter Edit mode and long-press/drag a tile to reorder it by grid displacement; app menu also offers move earlier/later. Release near the workspace edge in edit mode to transfer a tile to an adjacent page; a destination hint appears. This is ordered-grid reordering and adjacent-page transfer, not arbitrary free placement.
- Named folders with searchable member selection, editing, and removal; creating a folder does not remove original shortcuts.
- Native AppWidgetHost with system binding consent, provider configuration where available, up to two full-width widgets per page, independent preferred height, top/bottom placement and position swap, removal, and explicit unfinished-binding cancellation. Provider compatibility and size constraints still need device testing.
- Individual app labels, custom drawer categories and original/selected pack drawable overrides; search includes original and custom labels. Optional drawer category chips group visible apps by Android app category or a custom category. Hidden by default.
- Searchable local app drawer, hidden-app management, grid density, icon sizes, labels, light/dark drawer and wallpaper selection.
- Installed icon packs: reads supported compiled XML appfilter resources from packages advertising ADW/Nova/Apex theme intents; no pack code executed. Unmapped icons fall back to system icons. Asset-only and other formats are unsupported. Selected pack identifiers and validated individual label, category and icon overrides are included in portable backups.
- Original, rounded, circular and square icon masks; dock visibility, dock item ordering, A–Z or Z–A app drawer, folder mini-icon previews.
- Configure swipe up/down and double tap (double tap on empty workspace) to open drawer, search, edit, settings, or do nothing. Swipe up to open the drawer; long-press blank space or a page dot to edit. Compact page indicators use a selected pill and adjacent dots, with accessibility descriptions rather than visible page text.
- Export/import a versioned local layout file via Android document picker, with a 256 KiB size bound, strict field and value validation, and explicit replacement confirmation. Files contain app component identifiers and folder names; choose a trusted destination. Widget IDs are excluded; restore is blocked while widgets or an unfinished binding exist.
- Page zero, dock, hidden apps and preferences use the original local preference keys for upgrades. Upgrade runtime acceptance is pending.
- No advertising, telemetry, or account requirement. Internet permission supports only explicitly approved Universal Search AI requests and opt-in Glance weather. Weather needs separate consent plus Android approximate-location permission, runs only while Home is visible, and sends coordinates rounded to 0.1 degrees to Open-Meteo. Ordinary launcher functions remain local. Hidden apps are not a security boundary; widgets are third-party applications with their own permissions and privacy behavior. Cloud backup and device-transfer extraction are disabled for local data.

- Default home and drawer grids: 6 rows × 5 columns; 4–7 rows and columns independently configurable. Fresh or explicitly applied recommended layouts seed two complete rows of apps (10 with 5 columns, 12 with 6 columns, independent of row count), excluding dock apps and hidden apps. Manual app additions and removals are not limited to the recommended count; the available grid capacity is the limit. Existing layouts and page counts are not silently replaced; Settings → Apply recommended home & dock replaces page-one app shortcuts and dock after confirmation. Folders on page one must be moved first.
- Default dock chooses locally installed phone, SMS, mail, browser and camera handlers in order; unavailable or duplicate handlers leave unused spaces, rather than installing apps or inventing defaults. Translucent rounded gradient and border provide a frosted-glass appearance, without claiming actual wallpaper blur.
- Anchored, rounded app context popover with app icon, action glyphs and scrollable actions. No All apps/Edit buttons or clock on the normal home screen. Long press opens Home Editor; swipe up on the workspace or dock opens the drawer. Oversized legacy pages can scroll in edit mode without deleting shortcuts.

- Drawer toolbar: vector glyph controls for sort, categorize, search and settings. Search is hidden by default; tap its icon to open a rounded search field. Category chips and persistent search are configurable in settings. Independent drawer density targets six visible rows and five columns by default, with vertical scrolling.
- Onboarding and Home app selection settings offer Most used, Recently used, or Manual shortcuts. Opt-in modes rank successful launches made through this launcher only (not device-wide usage). A bounded local history of counts and timestamps is excluded from layout backups; Manual clears it. Recommendations use available apps as a fallback before history accumulates, exclude hidden and dock apps, and occupy page one while preserving the manual layout underneath until direct editing. Directly editing the recommended page or moving/deleting the first page converts the displayed shortcuts to Manual and clears the history; UI indicates the transition. Page reorder moves stored shortcuts and widget slot settings. Preview cards render app icons and generic widget placeholders rather than live widgets.
- Existing explicitly saved grid preferences remain unchanged on upgrade; adjust rows/columns or apply a recommended layout in settings.

- Home Editor bottom actions: Wallpapers, Launcher Settings and Widgets. A dedicated plus glyph adds a page. Page-local arrow/trash glyphs and long-press horizontal drag support reordering/deletion; tapping the centered preview opens icon editing.
- Full-screen categorized launcher settings cover home, drawer, appearance, gestures and privacy/recovery. Five columns by default, with explicit reset to 6 rows × 5 columns; existing customized grids are retained.
- Ten original built-in procedural wallpaper designs (mountains, dunes, auroras, planet and folded gradients) render locally up to 1440 × 3168. Browse thumbnails, preview, then explicitly apply to Android home wallpaper. SET_WALLPAPER is used for explicit wallpaper application; INTERNET is used only for optional approved AI requests and opt-in Glance weather. No storage permission, automatic wallpaper change or wallpaper backup request.
- Drawer closes by swiping down at the top or using Android system navigation, without an in-drawer back button.

- Favorites: long-press an app to add or remove it, tap the star in the drawer to filter, or manage the list in settings. Favorites are bounded to 200 apps, respect hidden-app filtering, and are included in local layout backups.
- Folder contents open in a three-column icon grid with member editing, ordering, moving to another page, and confirmed removal.
- Local recovery copy: manually save, restore, or delete a private layout snapshot. Import/restore saves the current layout in an atomic recovery file before replacing it; attempts to roll back on a failed commit. Widget host IDs and launch history are excluded. Restore is blocked until all widgets and pending bindings are removed. A new recovery copy replaces the previous one.
- Backup parser rejects duplicate keys, including equivalent escaped property names. A separate Clear launch history action removes counts/timestamps without changing the selected recommendation mode.
- App discovery and drawable lookup run on a cancellable background coroutine, with retained app list during refresh and a retry state if discovery fails. No new Android permissions.

- First-launch Setup Wizard: eight steps (welcome, home grid, home app selection, appearance, drawer, gestures, tips, review), with a recommended-settings shortcut, live draft previews, Back/Continue and explicit Skip/Finish. First-launch shortcut seeding waits until completion or skip; the selected column count determines the initial ten/twelve (or other two-row count) when enough apps are available. Existing shortcuts, page counts and widgets remain intact when reopening setup. Settings changes take effect only on Finish; Manual mode clears local launch history.
- Setup options include independent home/drawer grid densities, dock, private manual/recent/frequent modes, dark/light drawer, icon size and shape, app labels, categories, search and gestures. The final setup screen offers a prominent Set as default launcher button and a separate Finish setup without changing default action. Setup preferences save first; Android confirms the HOME role (Android 10+) or opens system home settings on older devices or if the role request fails. If already default, only Finish setup is shown. Wallpaper browsing remains optional and neither wallpaper nor default launcher is changed automatically. No new permissions.
- Getting started in Launcher Settings reopens Setup Wizard and a standalone Tips page. Gesture practice uses a harmless in-app surface and accessible alternative buttons, and does not change the real home screen. Existing users who completed the old onboarding are not forced through setup again.

- White Android status-bar text/icons on wallpaper-backed home and Home Editor in either drawer theme; opaque drawer, settings, setup, tips and wallpaper picker follow the selected light/dark theme. No wallpaper sampling or new permissions.

- Compact Home Editor action dock and miniature app docks use a shared translucent, rim-highlighted frosted-glass treatment (simulated, not real wallpaper blur). App shortcuts now open an anchored, animated, grouped menu with vector glyphs, clear app header and scrollable 48 dp action rows.
- Drawer opens with a 280 ms upward slide/fade and closes with a 220 ms downward transition. Home pages retain horizontal pager physics and add a subtle, bounded scroll-linked scale/fade; editing and Android reduced-motion setting disable page transforms. The shared dock and indicators stay fixed.

- Motion stability: drawer backdrop and content animate together, transitional layers ignore pointer input and accessibility, canceled/multi-pointer gestures cannot commit, search waits for settled drawer, and drawer shortcuts anchor to the pressed app. Disabled animations skip drawer/menu effects. No new permissions.

- Home Editor previews return to normal home; explicit Edit shortcuts enters a compact top editing mode with Done returning directly home. Removed legacy bottom toolbar and inline widget editing rows. Manage widget sizes/positions/removal from Home Editor. Shortcut rows retain their chosen icon size with widgets; overflowing pages scroll vertically, and the blank workspace, dock or page indicator can open the drawer.

- Long-press a widget to open launcher-owned options (resize, move, remove with confirmation). Provider taps remain delegated. Home Editor uses equal-height bottom actions and Add page in the header. See [Universal Search roadmap](docs/universal-search-roadmap.md) for planned local-first search.

- Universal Search phase 1: local ranked app search (labels, original names, package identifiers, accent normalization and one-edit/transposition tolerance), offline decimal arithmetic with percentage, and allowlisted Android settings shortcuts. Access exclusively through the home swipe-down gesture. No new permissions or query history.

- Universal Search presentation: choose Pull-down (default), Windowed, or Immersive. These apply only to home swipe-down. Shared calculator and settings shortcuts, ranked visible apps, no query history or new permissions. Search presentation preferences are included in layout backups.

- Swipe down on blank home space defaults to Universal Search: a drag-following search-bar preview and top-anchored search panel with a 260 ms entrance. Reduced-motion settings disable the animation. The default migration changes legacy unset or None once, retaining other custom assignments; selecting None afterward stays disabled. Drawer swipe-down still dismisses the drawer. No other Universal Search entry point exists.

- Drawer app icons retain their configured size when search, keyboard or instant results reduce the grid viewport; the grid scrolls with minimum accessible row height. Set as default launcher opens Android Home app settings directly from onboarding and settings; fallback role requests handle the result, and the app reports whether the selected default changed. The OS and user retain control of the home role.

- **Current search contract (v0.13.3):** Universal Search is a separate home-only experience, opened exclusively by swipe-down when assigned to Search. Pull-down is the default, with optional Windowed/Immersive presentation for that same gesture. No Universal Search entry point in the drawer, settings, home bar, swipe-up or double tap. Drawer search starts hidden each time and only filters installed visible apps, preserving sort/favorites/categories. Drawer rows retain their pre-search height and icons use an explicit fixed size; narrow screens reduce the effective column count when needed rather than squeezing icons. Legacy backup preferences remain readable but cannot reactivate retired entry points.

- v0.14.0 interaction preview: hold an app and drag to reorder visible home/dock slots or use the displayed page/dock targets. Release a stationary hold for the context menu, including an accessible Move app action. Drawer-to-home/dock copies a shortcut; moving an existing home/dock shortcut removes its source only after a successful destination write. Dock expands to 40 shortcuts with automatic overflow and configurable preferred Dock Pages (1–8). Existing folder and widget data remains independent.
- Package-scoped launcher PIN locks: 4–6 numeric digits, Keystore-backed salted HMAC verifier, persistent failed-attempt counter and 60-second lockout after five failures. PIN required for every launcher-mediated launch and for removing protection; excludes credentials from layout backup. Not an OS-wide lock: notifications, other apps, system surfaces, app data reset and other launchers may bypass it. Do not rely on it to protect sensitive data against a determined device user.
- Optional AI in Universal Search: OpenRouter only, fixed HTTPS endpoint, model/API key, per-question consent, bounded answers, no redirects or automatic external queries. Optional device-local encrypted credentials or session-only use; no local contacts, app catalog, history or files transmitted automatically. Data-collection-denied routing requested. Owner screenshots verify a standard OpenRouter answer; web citations and key persistence still require device acceptance.

- v0.14.1 direct drag preview supersedes the page-button target strip: hold an app, move your finger to lift the icon, and release on a visible home-grid cell or dock position. The activity captures the touch sequence across drawer dismissal; holding near a screen edge requests the adjacent home page after 650 ms. A small Drag-and-Drop Mode chip and highlighted grid cell appear during movement; Edit Mode is labeled in the editing toolbar. Sparse grid coordinates are saved alongside the existing membership list and included in layout backups and page reordering. Existing compact layouts are mapped bottom-aligned; occupied destinations swap or relocate to a free cell, rather than discard an app. Folder grouping by dropping and pixel-level off-grid placement are not implemented.

- v0.15.0 Universal Search: compact top-anchored floating panel, Frequent / Recent / New/Updated tabs and fixed-size icon grid, with Standard and Work badges at the upper left. Separate Android profile serial + component identities prevent duplicates from collapsing; launcher APIs enumerate only accessible, unlocked, non-quiet profiles and launch the exact profile. On Android 15+ use platform profile type; earlier releases conservatively label other accessible profiles without claiming Work. Private Space is not requested or exposed. Personal update timestamps use PackageManager; other profiles use available install timestamps. Frequent/Recent history is disabled until explicitly enabled in search or Settings, and can be cleared; no system-wide usage permission, query history, or portable profile/history metadata. The existing package PIN gate remains applied to both profile copies. Drawer and home shortcut membership are unchanged.

- v0.15.1: search suggestion consent and history deletion persist together before success is acknowledged; re-enabling starts with an empty local search history. Emulator verification checks both the saved consent flag and absence of history.

## Build and use
JDK 21, Gradle 9.4.1, Android SDK 37.1. Run:
```sh
python3 tests/source_contract.py
gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```
Install the debug APK on a disposable Android phone/emulator, then select GoreeCloud Launcher in Android default home settings. To return, select the previous home app before uninstalling. Debug signing is not production signing.

UI color provenance: docs/PROVENANCE.md. The original vector icon is provisional. AndroidX dependencies retain their respective upstream licensing.

## Device acceptance
For an authorized, unlocked test phone with a different default launcher and fewer than eight pages, run `python3 tests/device_smoke.py --serial TEST_SERIAL --confirm-test-device` after installing the debug build. Complete or dismiss onboarding before testing. It creates, reorders and deletes a temporary empty page and checks the drawer/settings, without changing the default home role. A failed test may leave the temporary page; inspect and remove it via Edit if empty. The script does not grant permissions, export personal data, apply wallpapers, or clear app data.

## Remaining acceptance
Physical phone, actual widget provider consent/configuration and cancellation, gesture and visual checks, upgrade acceptance, accessibility and release signing; freeform widget resizing/placement, folder drag grouping, continuous cross-page dragging, broader icon pack compatibility, notification dots, work profiles, real-device backup/import acceptance and MIPS integration. No Stable or Nova parity claim.

### v0.16.0 development preview

- Optional upper-right active notification counts on app icons; profile badges remain upper-left. Android notification access is explicitly approved by the user. Counts are profile-scoped, in-memory only, exclude ongoing and summary notifications, and respect Android badge eligibility. No notification message content, history, or network forwarding.
- Alternative explicit Android Home role request in Launcher Settings → Gestures & interaction, alongside the existing Android Home settings picker. Physical default-home troubleshooting remains necessary.

### v0.16.1 development preview

- Count, Dot, Off badge styles; existing enabled counts stay enabled.
- Optional folder-drop preview in Gestures & interaction: deliberate center hover for 550 ms over another app or existing home folder; ordinary placement remains the default. Runtime qualification pending.

Universal Search v0.17.1 development preview: compact header and single-line AI Support footer. Ordinary search settings allow screenshots; the separate AI credential editor and app PIN dialog remain screenshot-protected. AI remains off by default and requires per-question approval.

Universal Search v0.17.2 development preview: independent screenshot-enabled general settings window, compact grouped controls, separate protected AI credential editor. Both search settings and AI Support footer lead to general settings. Notification badge setup includes Android restricted-setting guidance and App info access; actual access remains user-granted through Android.

Universal Search v0.18.0 preview: independently configurable apps, contacts (explicit Android READ_CONTACTS grant), native shortcuts (current profile, default launcher role), calculator, device settings, and opt-in browser web search. Long-press app menus expose native shortcuts where available. Search source settings are included in layout export; no credentials or contacts.

Universal Search v0.18.1 preview: optional Android Keystore AES-GCM credential persistence, explicit key/budget check, Auto or custom model ID, separately approved OpenRouter web search with bounded server-tool steps and HTTPS citations. No credentials in layout backups; no automatic paid requests. Clear credentials to disable. Provider web tools are beta; real key, budget and cited responses need live verification.

0.18.2 preview: compact web/AI action row, no inactive AI buttons for blank queries, display-only Markdown, separate full answer reader and optional direct Ask AI consent setting (off by default; web always confirmed). Home Grid adaptive icon source pinned to GoreeCloud/brand-assets cfd54cc717b3e09293e971435a7b7a8ef8a36336 (PR #50), pending founder visual review.

0.18.3 preview: wrapping search actions for narrow displays, explicit question preview in consent, no keyboard reopening on return from settings or full answer, discard responses to changed or cleared queries.

0.19.0 preview: choose Balanced, Apps first, Contacts first or Web and AI first in Universal Search settings; order is local and portable in layout backup. Native blank-workspace gesture actions now include Android settings, Wallpapers and Notification access. Existing default gestures and home-only Universal Search remain unchanged.

0.19.1 preview: opt-in individual home/dock icon upward swipe opens a selected installed app, retains tap/hold, respects hidden apps and launcher PIN. Historical v0.19.1 browser provider choices superseded by the Brave-only v0.19.2 policy. Native shortcut results include pinned actions, match app and long labels, show owning app, and stay current-profile scoped. Gesture and search engine preferences are included in layout exports.

0.19.2 owner directive: Brave Search is the only Universal Search browser provider until GoreeCloud Search is built, stable and accepted. No alternate provider, custom URL or fallback; legacy engine settings are ignored, old layout backups remain importable, and explicit Search Brave is the only browser query action. Local search and optional OpenRouter AI are independent; OpenRouter web-assisted AI is separately consented and is not guaranteed to use Brave.

0.20.0 candidate: owner rejected the Home Grid icon; new Focus Grid source in brand-assets PR50 commit 986f3ac was explicitly approved as the official Launcher icon on December 2, 2026. Adds typed-result category filters, compact result-order and presentation dropdowns, optional standard-profile badges (off by default, work and duplicates always distinguished), structured About information. No new permissions or external providers.

0.20.1 stabilization: resume refreshes already-connected notification listener, coalesces refresh bursts and cancels pending refreshes on disconnect/opt-out; listener status visible. CI checks non-debuggable unsigned release packaging (never published) and retains debug preview artifact. Emulator regression coverage adds permission revoke/regrant and category filtering. No new features or permissions.

0.20.2 stabilization: observe listener connection and count state before permission gating so Compose can redraw after re-grant, reject obsolete listener refreshes. Retain exact emulator revoke/regrant assertion; root cause hypothesis requires hosted runtime verification. No signing or layout changes.

0.20.3 final-version qualification (code 50; unpublished): test the pinned Build 48 preview, protected Build 49 migration bridge and strictly newer production-only-shaped Build 50 with disposable keys. The numeric version is not an official stable designation until production signing, recovery and migration gates pass.


## Current owner directive — December 7, 2026 (server selection confirmed December 21, 2026)
SearXNG remains the sole conventional web-search provider type until qualified stable GoreeCloud Search replaces it. Web search is disabled by default; users must enter their own HTTPS SearXNG server, then enable web search separately. No owner-specific default, arbitrary URL template, alternate provider or fallback. Origin and consent are device-local and excluded from portable layout backups; legacy web-enabled settings do not grant new consent. Search sends the selected query only via explicit browser handoff; browser privacy and redirects are outside Launcher control. OpenRouter is the sole alternative AI knowledge and explicitly confirmed AI-web tool until stable GoreeCloud AI permanently replaces it. Knowledge-only requests require data-collection-denied/ZDR routing and required parameters; no weaker retry. Web-tool processing has separate terms. Free routing is optional; availability and costs vary. Returned model/provider/token/cost metadata displayed only when supplied. No automatic transmission of local catalog, contacts, files or history. No new credential access or live AI calls. Local and connected-provider search remain unaffected. Historical migration identifiers are not selectable providers.
