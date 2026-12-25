# Moving from v0.20.3 to a later build

Status, December 25, 2026: **tested on an Android 16 emulator with the public v0.20.3 file and a debug build of 0.20.32; not yet with a signed build or on a physical phone.** No later release is published. Do not uninstall v0.20.3 until a signed release says these steps are qualified.

## Why a normal update does not work

Android installs an update only when its signing certificate matches the installed app, or when the update carries proof that the old certificate approved the new one. v0.20.3 and later candidates use different certificates, and the candidates carry no such proof.

| Build | Certificate SHA-256 |
| --- | --- |
| Public v0.20.3 (50) | `f909d55d47331c530a9831fcd13738602c96c263a54766c1933ef9027f69f453` |
| Signed candidates 63 and 64 | `6225eece30a4da94e03c43889c81b1074ea34c24089893a3f8171daa1bfd4cfb` |

Moving therefore means exporting the layout, uninstalling, installing the new build and importing the layout. If the old signing key becomes usable again, a rotation bridge could allow an in-place update on Android 9 and later instead.

## Steps

1. In v0.20.3, hold a free spot on Home and open **Settings**, then **Layout backup and restore**, then **Export layout**. Save it **outside the app**, such as in Downloads. The app's own local recovery copy is deleted when the app is uninstalled.
2. Check in the Files app that the file is there and not empty. Android may add an ending, so it can be called `GoreeCloud-Launcher-layout.properties.txt`. That is fine.
3. Note the widgets in use, and any app PINs and AI settings.
4. Make sure another Home app is available, then uninstall v0.20.3.
5. Verify the new APK's checksum and certificate against its release notes, then install it.
6. Go through setup, or choose **Review recommended settings** and finish. What you choose there about the layout is replaced in the next step.
7. Open **Settings**, **Privacy & recovery**, **Layout backup and restore**, then **Import layout**. Choose the file and confirm with **Restore**. Do this before adding widgets, because import is blocked while widgets exist.
8. Set GoreeCloud Launcher as the default Home app.

New on Home are GoreeCloud Glance and a GoreeCloud folder. They take free places and can be turned off. The wallpaper is the one chosen in setup.

## What carries over

Home pages, icon positions, dock, folders, favorites, hidden apps, grid sizes, appearance, gestures, icon pack and per-app labels, categories and icons.

## What must be set up again

Widgets, app PINs, AI credentials, launch history, work-profile shortcuts, notification access and contacts permission. Web search uses Startpage until you connect a GoreeCloud Search server, and can be turned off.

## Evidence

The actual v0.20.3 encoder was run against the Build 65 decoder with synthetic layouts. Every boolean, option and grid value, all icon sizes offered by v0.20.3 (40, 48 and 56), folders, icon positions and eight pages imported unchanged. `LayoutBackupTest` retains a fixed v0.20.3-format sample.

On December 25, 2026 the whole way was done on an Android 16 emulator: the public v0.20.3 file (SHA-256 `76e3e0f49e456d1c18ac2967673257f142b795736e8f778eae8a3cdf49052ad1`) was set up with a folder, a gap between icons, swapped icons, icon size 56, rounded icons, the dark theme, categories and Z to A sorting; the layout was exported to Downloads, the app uninstalled, a debug build of 0.20.32 installed, and the file imported. All 24 values were the same afterwards, every icon stood in its place, and a restart changed nothing. A signed build, a physical phone, a hidden app, an icon pack and more than two pages were not part of it.
