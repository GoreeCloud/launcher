# GoreeCloud Launcher

Native Android home-screen replacement, inspired by the customizability of Nova Launcher. Development preview, not a Nova fork. Android 8+; no server or network permission.

## Current scope
- Android HOME intent and user-controlled default-home selection.
- Wallpaper-backed workspace, live clock and date, app grid and dock.
- Swipe up or tap All apps; alphabetic local drawer and search.
- Long-press an app to pin/unpin, hide from drawer or open Android app info.
- Local grid density, icon size, labels and drawer theme preferences.
- No telemetry, ads, account, accessibility service or broad package-query permission.
- Hidden apps are not a security boundary. No cloud backup.

## Build
Use JDK 17 or 21, Gradle 8.13 and Android SDK 36; from the root run `./gradlew :app:assembleDebug :app:lintDebug` (if the wrapper is present) or `gradle :app:assembleDebug :app:lintDebug`. Install the debug APK on a disposable Android phone/emulator and explicitly select GoreeCloud Launcher in Android default home settings. Switch back to the original home app before uninstalling.

UI colors are derived from the pinned GoreeCloud UI token source; see docs/PROVENANCE.md. The icon is a temporary original vector, pending central brand approval.

## Remaining release gates
App widgets, drag/reorder, multiple pages, folders, work-profile support, notification dots, icon packs, backup/import, per-app gesture customization, physical phone and accessibility acceptance, signed release, shared platform integration qualification. No parity or Stable claim.
