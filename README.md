# GoreeCloud Launcher

A native, privacy-first Android home-screen replacement inspired by Nova Launcher customization. Original Apache-2.0 source, not a Nova fork. Android 8+; no backend required.

## Development preview 0.6.0
- Kotlin and Jetpack Compose primary UI with GoreeCloud UI token-derived surfaces and non-purple blue info accent.
- Android HOME role, system wallpaper, minimal home workspace and translucent dock.
- Up to eight swipeable pages; add pages, delete an empty last page, pin apps to the current page, transfer apps or folders between pages.
- Enter Edit mode and long-press/drag a tile to reorder it by grid displacement; app menu also offers move earlier/later. Release near the workspace edge in edit mode to transfer a tile to an adjacent page; a destination hint appears. This is ordered-grid reordering and adjacent-page transfer, not arbitrary free placement.
- Named folders with searchable member selection, editing, and removal; creating a folder does not remove original shortcuts.
- Native AppWidgetHost with system binding consent, provider configuration where available, up to two full-width widgets per page, independent preferred height, top/bottom placement and position swap, removal, and explicit unfinished-binding cancellation. Provider compatibility and size constraints still need device testing.
- Individual app labels, custom drawer categories and original/selected pack drawable overrides; search includes original and custom labels. Drawer tabs group visible apps by Android app category or a custom category.
- Searchable local app drawer, hidden-app management, grid density, icon sizes, labels, light/dark drawer and wallpaper selection.
- Installed icon packs: reads supported compiled XML appfilter resources from packages advertising ADW/Nova/Apex theme intents; no pack code executed. Unmapped icons fall back to system icons. Asset-only and other formats are unsupported. Selected pack identifiers and validated individual label, category and icon overrides are included in portable backups.
- Original, rounded, circular and square icon masks; dock visibility, dock item ordering, A–Z or Z–A app drawer, folder mini-icon previews.
- Configure swipe up/down and double tap (double tap on empty workspace) to open drawer, search, edit, settings, or do nothing. Swipe up to open the drawer; long-press blank space or a page dot to edit. Page dots have accessibility descriptions, not visible page text.
- Export/import a versioned local layout file via Android document picker, with a 256 KiB size bound, strict field and value validation, and explicit replacement confirmation. Files contain app component identifiers and folder names; choose a trusted destination. Widget IDs are excluded; restore is blocked while widgets or an unfinished binding exist.
- Page zero, dock, hidden apps and preferences use the original local preference keys for upgrades. Upgrade runtime acceptance is pending.
- No network permission, advertising, telemetry, or account requirement. Hidden apps are not a security boundary; widgets are third-party applications with their own permissions and privacy behavior. Cloud backup and device-transfer extraction are disabled for local data.

- Default home grid: 5 rows × 6 columns; 4–7 rows and columns independently configurable. Fresh or explicitly applied recommended layouts seed two apps per row (10 at 5 rows, 12 at 6 rows), excluding dock apps and hidden apps. Existing layouts are not silently replaced; Settings → Apply recommended home & dock replaces page-one app shortcuts and dock after confirmation. Folders on page one must be moved first.
- Default dock chooses locally installed phone, SMS, mail, browser and camera handlers in order; unavailable or duplicate handlers leave unused spaces, rather than installing apps or inventing defaults. Translucent rounded gradient and border provide a frosted-glass appearance, without claiming actual wallpaper blur.
- Anchored, rounded app context popover with app icon, action glyphs and scrollable actions. No All apps/Edit buttons or clock on the normal home screen. Long press opens edit mode; swipe up on the workspace or dock opens the drawer. Oversized legacy pages can scroll in edit mode without deleting shortcuts.

## Build and use
JDK 21, Gradle 9.4.1, Android SDK 37.1. Run:
```sh
python3 tests/source_contract.py
gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```
Install the debug APK on a disposable Android phone/emulator, then select GoreeCloud Launcher in Android default home settings. To return, select the previous home app before uninstalling. Debug signing is not production signing.

UI color provenance: docs/PROVENANCE.md. The original vector icon is provisional. AndroidX dependencies retain their respective upstream licensing.

## Device acceptance
For an authorized, unlocked test phone with a different default launcher and fewer than eight pages, run `python3 tests/device_smoke.py --serial TEST_SERIAL --confirm-test-device` after installing the debug build. It creates and deletes a temporary empty page and checks the drawer/settings, without changing the default home role. A failed test may leave the temporary page; inspect and remove it via Edit if empty. The script does not grant permissions, export personal data, or clear app data.

## Remaining acceptance
Physical phone, actual widget provider consent/configuration and cancellation, gesture and visual checks, upgrade acceptance, accessibility and release signing; freeform widget resizing/placement, folder drag grouping, continuous cross-page dragging, broader icon pack compatibility, notification dots, work profiles, real-device backup/import acceptance and MIPS integration. No Stable or Nova parity claim.
