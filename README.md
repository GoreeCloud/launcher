# GoreeCloud Launcher

A native, privacy-first Android home-screen replacement inspired by Nova Launcher customization. Original Apache-2.0 source, not a Nova fork. Android 8+; no backend required.

## Development preview 0.3.0
- Kotlin and Jetpack Compose primary UI with GoreeCloud UI token-derived surfaces and non-purple blue info accent.
- Android HOME role, system wallpaper, live date/time, persistent workspace and dock.
- Up to eight swipeable pages; add pages, delete an empty last page, pin apps to the current page, transfer apps or folders between pages.
- Enter Edit mode and long-press/drag a tile to reorder it by grid displacement; app menu also offers move earlier/later. This is ordered-grid reordering, not arbitrary free placement.
- Named folders with searchable member selection, editing, and removal; creating a folder does not remove original shortcuts.
- Native AppWidgetHost with system binding consent, provider configuration where available, one full-width widget per page, coarse height adjustment, removal, and explicit unfinished-binding cancellation. Provider compatibility and size constraints still need device testing.
- Searchable local app drawer, hidden-app management, grid density, icon sizes, labels, light/dark drawer and wallpaper selection.
- Original, rounded, circular and square icon masks; clock/dock visibility, dock item ordering, A–Z or Z–A app drawer, folder mini-icon previews.
- Configure swipe up/down and double tap on empty workspace to open drawer, search, edit, settings, or do nothing. Visible controls remain available.
- Export/import a versioned local layout file via Android document picker, with a 256 KiB size bound, strict field and value validation, and explicit replacement confirmation. Files contain app component identifiers and folder names; choose a trusted destination. Widget IDs are excluded; restore is blocked while widgets or an unfinished binding exist.
- Page zero, dock, hidden apps and preferences use the original local preference keys for upgrades. Upgrade runtime acceptance is pending.
- No network permission, advertising, telemetry, or account requirement. Hidden apps are not a security boundary; widgets are third-party applications with their own permissions and privacy behavior. Cloud backup and device-transfer extraction are disabled for local data.

## Build and use
JDK 21, Gradle 9.4.1, Android SDK 37.1. Run:
```sh
python3 tests/source_contract.py
gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```
Install the debug APK on a disposable Android phone/emulator, then select GoreeCloud Launcher in Android default home settings. To return, select the previous home app before uninstalling. Debug signing is not production signing.

UI color provenance: docs/PROVENANCE.md. The original vector icon is provisional. AndroidX dependencies retain their respective upstream licensing.

## Remaining acceptance
Physical phone, actual widget provider consent/configuration and cancellation, gesture and visual checks, upgrade acceptance, accessibility and release signing; full widget resizing/placement, folder drag grouping, drag across pages, external icon packs, notification dots, work profiles, real-device backup/import acceptance and MIPS integration. No Stable or Nova parity claim.
