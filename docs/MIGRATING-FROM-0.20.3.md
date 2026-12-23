# Moving from v0.20.3 to a later build

Status, December 21, 2026: **draft; not yet tested on a device.** No later release is published. Do not uninstall v0.20.3 until a signed release says these steps are qualified.

## Why a normal update does not work

Android installs an update only when its signing certificate matches the installed app, or when the update carries proof that the old certificate approved the new one. v0.20.3 and later candidates use different certificates, and the candidates carry no such proof.

| Build | Certificate SHA-256 |
| --- | --- |
| Public v0.20.3 (50) | `f909d55d47331c530a9831fcd13738602c96c263a54766c1933ef9027f69f453` |
| Signed candidates 63 and 64 | `6225eece30a4da94e03c43889c81b1074ea34c24089893a3f8171daa1bfd4cfb` |

Moving therefore means exporting the layout, uninstalling, installing the new build and importing the layout. If the old signing key becomes usable again, a rotation bridge could allow an in-place update on Android 9 and later instead.

## Steps

1. In v0.20.3, export the layout to a file **outside the app**, such as Downloads. The app's own local recovery copy is deleted when the app is uninstalled.
2. Confirm that the exported file exists and is not empty.
3. Note the widgets in use, and any app PINs and AI settings.
4. Make sure another Home app is available, then uninstall v0.20.3.
5. Verify the new APK's checksum and certificate against its release notes, then install it.
6. Import the layout file before adding widgets, because import is blocked while widgets exist.
7. Set GoreeCloud Launcher as the default Home app.

## What carries over

Home pages, icon positions, dock, folders, favorites, hidden apps, grid sizes, appearance, gestures, icon pack and per-app labels, categories and icons.

## What must be set up again

Widgets, app PINs, AI credentials, launch history, work-profile shortcuts, notification access and contacts permission. Web search uses Startpage until you connect a GoreeCloud Search server, and can be turned off.

## Evidence

The actual v0.20.3 encoder was run against the Build 65 decoder with synthetic layouts. Every boolean, option and grid value, all icon sizes offered by v0.20.3 (40, 48 and 56), folders, icon positions and eight pages imported unchanged. `LayoutBackupTest` retains a fixed v0.20.3-format sample. This does not cover uninstall, installation or import on a real device.
