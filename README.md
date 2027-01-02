# GoreeCloud Launcher

<img src="docs/brand/launcher.svg" width="96" alt="GoreeCloud Launcher icon: a home that opens onto a sunset">

A home screen for Android phones: private, native and open source. No account, no ads, no analytics, no server needed. Kotlin and Jetpack Compose, Android 8 and later, [Apache-2.0](LICENSE).

## Status

| | Version |
| --- | --- |
| Published | [v0.20.3](https://github.com/GoreeCloud/launcher/releases/tag/v0.20.3) (Build 50) |
| In development | v0.20.36 (Build 83), not published |

Newer builds are signed with a new key, so v0.20.3 cannot update to them directly. The [way to move with your layout](docs/MIGRATING-FROM-0.20.3.md) was tried from start to end on an emulator.

## What it does

- **Personal and Work apart.** With an Android Work profile, Work has its own home, dock, drawer, folders, widgets and wallpaper. Nothing can be moved across. Only Universal Search finds apps in both.
- **Home your way.** Up to five pages, a grid of 4 to 7 rows and columns, folders, a dock, placing by hand or sorting by use, and a lock against accidental changes.
- **GoreeCloud Glance.** Time, weather and battery on Home. The Work home has Workday, Waiting and a switch that pauses Work. Two Android widgets, Glance and Favorites, for any home screen.
- **Universal Search.** Swipe down for apps, shortcuts, contacts, files you chose, settings, calculations, units and the web.
- **Icons from other apps.** When a browser or another app asks to add an icon, you decide.
- **Twenty original wallpapers,** or your own photo, moved and zoomed on the real Home. Android's own wallpaper is never changed.
- **A copy you keep.** The layout can be saved to a file and loaded again.

[All features](docs/IMPLEMENTED%20FEATURES.md) · [Changelogs](docs/CHANGELOGS.md) · [Roadmap](docs/ROADMAP.md) · [Planned](docs/PLANNED%20FEATURES.md)

## Privacy

Everything essential works offline. These parts are optional and ask first:

| Permission | Used for |
| --- | --- |
| Internet | Weather, web search and AI answers, only after you turn them on or ask |
| Approximate location | Weather, rounded to about 10 km |
| Contacts | Finding contacts in Universal Search |
| Calendar | Today's meetings and the next one in Workday |
| Notification access | Badge numbers. The text of notifications is never read |

An app PIN protects an app inside this launcher. It is not Android security: the app can still be opened in other ways.

## Build

JDK 21, Gradle 9.4.1 and Android SDK 37.1.

```sh
python3 tests/source_contract.py
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Install the debug build on a test phone or emulator, and choose GoreeCloud Launcher as the home app in Android's settings. The larger tests in `tests/` are for disposable emulators only.

## More

[Where artwork, colors and libraries come from](docs/PROVENANCE.md) · [Connected services](docs/INTEGRATIONS.md) · [For contributors](CONTRIBUTING.md) · [How a build is checked](docs/CI-QUALIFICATION.md) · [Notes on early versions](docs/HISTORY-BEFORE-0.20.18.md)

Other libraries keep their own licenses.

<sub>Internal document revision: rev.1 · External document version: Unassigned · Last edited: 2027-01-02T01:16:30+00:00</sub>
