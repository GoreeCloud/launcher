# Changelogs

| Document control | Value |
| --- | --- |
| Internal document revision | rev.3 |
| External document version | Unassigned |
| Last edited | 2027-01-02T02:58:49+00:00 |

## Unreleased — start guard for Rescue Mode

- The launcher notices when it failed to start three times in a row. On Android 11 and later only crashes and hangs count; closing it for memory, a force stop or an update does not. On older versions Android gives no reason, so a start that never finished counts. A start that works for ten seconds, leaving Home, or a new build clears the count.
- Nothing is shown yet. Rescue Mode will use it once its screen is built. The guard has its own small file on the phone, holds only three numbers, and never reads or changes the layout.

## Unreleased — Universal Search

- The keyboard Search key no longer sends unmatched queries to the browser. Use the web search row to choose when to send a query.

## Unreleased — 0.20.36 (83) — Work widgets, search bar in the app drawer, beaches and earth

- **Three Work widgets** replace the single Work Brief card. **Workday** shows the next meeting with a ring that counts down, its time and place, and the whole day as one line. When nothing is left today it says when the next meeting is, up to four days ahead. **Waiting** shows how many notifications wait and in which Work apps. **Work switch** pauses Work after Android's own question. Each can be moved, resized and turned off on its own; they share one style, and a new warm glass is the first choice. The founder approved the drawing on December 27, 2026.
- A Work home from an earlier version keeps every icon where it is. The two new widgets appear only where they fit without moving anything, and not for someone who had hidden Work Brief. All three are in **Widgets**.
- Workday now also reads today's earlier meetings and the place of a meeting from the shared Work calendar. As before, it is off until you turn it on, and nothing is saved or sent.
- **Search bar in the app drawer:** always at the top, with sort and filter inside. It replaces the row of buttons. The keyboard opens only when you tap it, and Enter opens the first app. Sort opens a small panel. Filter offers favorites, categories and, with one home, profiles; a dot shows when a filter is on. Launcher Settings are in the same panel. The founder approved the drawing on December 27, 2026.
- The setting for showing categories is gone, because the filter always offers them.
- **Wallpapers:** all twenty are new. Personal has ten beaches: Golden Hour, Shoreline, Balance, Nautilus, Palm Shade, Lagoon, First Sail, Dune Path, Sea Glass and Moonlit Tide. Work has ten scenes of the earth: Clay Steps, Dunes, Canyon, Terracotta, Olive Shade, Raked Sand, Agate, Tree Rings, Layers of Earth and Forest Mist. A home that used an earlier design gets the first of its set; an own photo and the Android wallpaper stay. The founder approved them on December 27, 2026.
- Wallpapers are shown brighter and closer to their real colors. The names below the icons have a softer, stronger shadow instead.

## Unreleased — 0.20.35 (82) — animations of its own and icon masking

- **Icon animations:** when Home opens after unlocking, the icons light up like windows in the evening, the dock first. A tapped icon dips like a tile on water and its app grows out of it. A new app falls onto the water and its neighbors bob once; a removed one sinks and its light goes out. While Home is edited, the icons float gently. The founder approved the films on December 27, 2026.
- **Widget animations:** Glance wakes up with a rising sun and a filling battery ring, and its minute rolls over. A line of light walks around the place of a new widget, then it opens like a door; a removed one closes. A new size or place is reached softly.
- **Drag to resize** in the menu of a widget: its end and bottom edges follow the finger and settle on whole cells. The buttons for each step stay.
- **Icon masking**, in Settings, Appearance: one shape for every icon, Rounded, Circle, Square, Drop or Home. A small icon gets a plate in its own color, so nothing is cut off. It is off unless you turn it on. It replaces **Icon shape**; a shape chosen earlier stays.
- Icon and widget animations each have a switch in Settings, Appearance. None of them runs when Android's own animations are off. They never change where something is, so taps, drags and screen readers are not disturbed.
- When Android closes an app, only Android decides how that looks: a launcher from outside the system may not shrink it back into its icon. The water under the icon moves once when you return.
- **Security problems:** `SECURITY.md` and **Report a security problem** in settings lead to GoreeCloud Support.

## Unreleased — 0.20.34 (81) — Reset to my setup and Earlier versions

- **Reset to my setup:** the launcher remembers how both homes looked right after setup. **Settings, Privacy & recovery, Reset to my setup** shows Now and Your setup side by side and brings back icons, folders, dock, pages, wallpapers, look, grid, gestures and widgets. Apps, their data, App Lock, hidden apps, favorites, history and search settings stay as they are. **Undo** returns exactly to before. The founder approved the drawing on December 26, 2026.
- A phone that was set up with an older version chooses its starting point once: how it looks now, or setup again.
- **Earlier versions:** a copy is saved on the phone before a reset, a layout file, an update and a change of pages. The page says in plain words what each one changes. The starting point always stays, and the newest ten others.
- The copies never leave the phone and hold no app locks, hidden apps, favorites, history, search, weather or keys. When the Work profile is removed, its data leaves the copies too. An own photo is kept with the copy that used it.
- A widget that was removed meanwhile, or whose app is gone, must be added again; the page says so before.

## Unreleased — 0.20.33 (80) — tips on the real screen, new Work wallpapers

- **Tips:** after the first setup, four tips show the most important gestures on your own Home: swipe up for all apps, swipe down to search, hold an icon, hold a free spot. A trail of light in the colors of the icon shows the gesture. Each tip is over when you did it, and the real screen opens. **Skip tips** ends them. The founder approved the drawings on December 25, 2026.
- With a new Work home, one more tip in its midnight colors shows the way there. Universal Search shows once, below a result, that it can calculate and convert.
- **Settings, Getting started, Tips** shows each one again on the real screen, and has one switch to turn them off. It replaces the old page of written advice.
- An update does not start the tips, and going through setup again does not either. A gesture set to something else has no tip. Screen readers get the same actions without a gesture, and the light stands still when animations are off.
- What was seen is kept on this phone only and is not part of a layout file.
- **Uninstall** is in the menu of an app on Home, in the dock, in the app drawer and in folders, for Personal and Work apps. It opens Android's own question, and only Android removes the app. Apps that belong to the phone do not offer it, nor where an organization forbids it.
- **GoreeCloud folder on both homes:** Personal keeps its GoreeCloud folder when a Work home exists; until now it was only in Work. A home shows the folder only while its profile has GoreeCloud apps. Without any, it takes no place, and it comes back to the same place with the first one. A folder that was hidden in Settings stays hidden.
- **Work wallpapers:** all ten are new. Productivity: Morning Desk, On Time, Signature. Business: High Rise, Growth, Strategy. Artwork: Gallery, Pages, Satin, Evening Glass. They have few colors, real materials and one clear light, and stay calm behind icons. The founder approved them on December 26, 2026. A Work home that used an earlier design gets Morning Desk; an own photo stays. Personal is unchanged.
- **Added permission:** REQUEST_DELETE_PACKAGES, which Android requires for opening its uninstall question. It does not allow removing anything by itself.
- **Documents:** a new README that says what the launcher is today, a current page about connected services and a short [guide for contributors](../CONTRIBUTING.md).

## Unreleased — 0.20.32 (79) — icons from other apps

- **Add to Home:** when another app asks to add an icon, such as a website in a browser, the launcher now asks “Add to Home?” with the icon, its name, the app that asks and the place. Nothing is added without **Add**. The founder approved the drawing on December 25, 2026. Until now the launcher could not do this in any app (issue 98).
- The icon takes the first free place and nothing else moves. With several pages, **Change** chooses another one. It can be moved, put into a folder or the dock, and removed like an app. An icon of a Work app goes to Work only.
- Its name and picture follow the app that made it. An icon that its app turned off or no longer offers turns gray and says why when tapped. An app with a Launcher PIN asks for it here too.
- When the last copy of such an icon is removed, its record and picture are deleted and Android is told. Removing the app removes its icons. A saved layout file never contains them, because they work on this phone only; the same holds for the copy made before a layout is imported.
- The question can be opened by any app, as Android requires. It accepts only what Android itself confirms as a real request.
- No permission is added. Asking to add a widget is not supported yet.
- The steps for [moving from v0.20.3](MIGRATING-FROM-0.20.3.md) were tried from start to end with the public file and corrected.

## Unreleased — 0.20.31 (78) — new wallpapers and your own photo in place

- **Wallpapers:** all twenty are new artwork made for this launcher, from the world inside its icon: the home, the sunset, the water, the hills and the floating app tiles, in the icon's own colors. Ten warm ones for Personal and ten at midnight for Work. The founder approved them on December 25, 2026. A chosen wallpaper of an earlier version is replaced by the first new one of the same home.
- **Your photo:** a photo can be moved and zoomed on the real Home, with the apps on top or hidden, by finger, with a slider, or with a screen reader. It can be adjusted again later. Nothing changes until it is used, and a photo that is not used is deleted.
- **Glance weather:** the picture still moves for seven seconds when the weather appears and then stands still. Until now every one of those frames drew the whole Home again, up to 90 times a second, and worked out the outlines of the clouds each time. Now only the weather picture is drawn again, about 30 times a second, and the outlines are prepared once. It looks the same.
- No permission changes. The position of an own photo is saved with it and is removed with the photo or the Work home.

## Unreleased — 0.20.30 (77) — two Android widgets

- **Glance** and **Favorites** are now in the phone's widget list and work on any home screen, in wide, small and slim sizes, in light and dark, and with large text. The founder approved their drawings on December 24, 2026.
- **Glance** shows the time, the date, the weather, and what comes next: a low battery first, then an alarm of the next 24 hours, then sunrise or sunset. Its view follows the time of day, and turns gray when the sky is covered. It never reads the weather or the location by itself. Weather older than an hour shows its time, and after twelve hours it is gone.
- **Favorites** opens the favorite apps. An app with a Launcher PIN shows a lock and still asks for it. Hidden apps, Work apps and removed apps never show.
- **Favorites** in Launcher Settings is now one list with a search field where apps can be added as well as removed.
- The last weather reading is kept on the phone for the widget, without any place. Sunrise and sunset stay in memory only. Turning weather off removes the reading.
- **Fixed:** the free space of a home could run through the middle of a widget and stretch it, when an app or folder stood beside its lower row. A widget now always gets exactly the rows it asks for.
- No permission is added. The Glance and Work Brief that the launcher draws itself are unchanged.

## Unreleased — 0.20.29 (76) — new app icon

- **App icon:** a home that opens onto a sunset, with three apps on the water. The founder approved it on December 24, 2026. Setup and Privacy & about show it too, at the same size within its tile as Android does, and themed icons use its one-color version.
- Everything else is the same as 0.20.28, which was signed but never distributed. No permission, data or setting changes.

## Unreleased — 0.20.28 (75) — search, settings, setup, wallpapers

- **Universal Search:** the settings button is gone, and launcher settings opened from a result are no longer blurred behind the search window. Choices sit in one row (All, Apps, Personal, Work, Files, Shortcuts, Contacts, Settings, Web). The best match is a wide row with its own shortcuts. App shortcuts of the Work profile are found too. Launcher settings are results, and their switches work in place. The search key opens the first match, or searches the web when there is none.
- **GoreeCloud Glance** replaces At a glance and is made of separate glass tiles: a large time with the date and what comes next, the weather picture with high and low, and rings for battery and rain. It is two rows tall and can be made one row. An existing Glance grows once, only when the row below it is free.
- **Work Brief** uses the same tiles: what is waiting, the next meeting or Pause Work, and four Work apps.
- **Dock:** Frosted glass is the default and shows a soft copy of the launcher wallpaper. The earlier Glass style is now Dark glass.
- **Glance clock** always fits its tile. From 10 to 12 it could lose the last letter of AM or PM. A date that does not fit is shown short instead of cut.
- **Empty dock:** a dock without apps offers Add apps to your dock instead of an empty strip.
- **Privacy & about** shows the launcher icon beside its name and version.
- **Wallpapers:** the 28 drawn designs are replaced by 20 rendered pictures: ten from nature for Personal and ten from technology for Work. A home that used a retired design gets the default of that home.
- **Settings:** a short list of places instead of one long list: Personal home and Work home first, then what both share. A place shows its usual settings by name and value; the others wait behind More options. Search finds all of them.
- **App drawer:** a Drawer background setting with Frosted glass (default), Blurred, Tinted, Dark glass, Transparent and Solid.
- **Setup:** eight steps over the chosen wallpaper, with a Work step when the device has a Work profile. Nothing is applied before it is finished.
- **Folders:** an open folder sits at the bottom of the screen and grows upward, nearly as wide as the screen, with five columns like the app drawer and as many rows as fit. A saved three-column setting, the old default, is replaced once.
- **Home Editor:** Profiles is removed (it stays in Settings). The first button is GoreeCloud AI, drawn as the one-color version of its official icon, when that app is installed. It opens the Work copy when there is one. Previews show the wallpaper of their home.
- **Widgets:** GoreeCloud widgets come first and other widgets are grouped by app.
- **Personal home** has no GoreeCloud folder by default when a Work home exists.
- **App icon:** a home with Personal and Work windows, approved by the founder on December 24, 2026. It replaces Focus Grid.
- No permission is added. The app is about 4 MB larger because of the wallpapers.

## Unreleased — 0.20.27 (74) — next Work meeting

- Work Brief can show the next meeting of the Work calendar within 24 hours and opens it in the Work calendar app. It is off until it is turned on, and Android then asks for calendar access. Android 10 or later.
- Only the title, start and end of Work calendar entries are read, for display. Nothing is saved, searched or sent, and the Personal calendar is not read.
- Android shares a Work calendar only when the launcher is also installed in the Work profile and the organization allows it. The card says which of these is missing. When Android answers with nothing, it says that no meeting is shared, not that there are none.
- Added permission: READ_CALENDAR. Removed permission: SET_WALLPAPER, which is no longer used.

## Unreleased — 0.20.26 (73) — Work Brief and Glance styles

- Work Brief is on the Work home by default. It shows how many notifications wait in which Work app, opens them with a tap, and can pause Work. When nothing is waiting it offers the Work apps opened last. It counts notifications and never reads them, and it says so when counts are turned off.
- At a glance has five styles: weather picture, transparent, frosted, blur and glass. It also shows the next alarm within a day, or a low battery. It needs no new permission.
- Work Brief has five styles: glass, frosted, tinted, blur and solid. The blur style uses a very small copy of the launcher wallpaper, not a screen capture.
- Drawn wallpapers are saved in the launcher cache, so a later start reads them instead of drawing them again.

## Unreleased — 0.20.25 (72) — wallpapers for each home and closer icon lines

- Personal and Work each have their own wallpaper, with 14 original designs per profile and none shared. Eight designs are new. The picture fades with the swipe between the homes.
- The launcher draws the wallpaper itself. It no longer changes the Android home or lock wallpaper. After the update Personal keeps the Android wallpaper until another one is chosen, and Work starts with Obsidian Glass.
- A photo can be used for each home through the Android photo picker, without storage permission. It is copied into private launcher storage and deleted when another wallpaper is chosen or the Work home is removed.
- Dimming can be set for each home. Bright pictures are toned down automatically so white labels stay readable.
- Lines of Home icons are closer together, up and down, and stay above the dock. Widgets at the top of a page stay at the top. Home spacing in Launcher Settings sets both directions; side to side still uses the full width by default. Icons keep their places, and layout backups include the setting.

## Unreleased — 0.20.24 (71) — Personal and Work homes

- With a Work profile, Personal and Work each have one home with its own apps, folders, widgets, dock, app drawer and app ranking. Swiping between them loops. The launcher asks before it sets up the Work home.
- Items cannot be moved, pinned or dropped into the other home. Universal Search still finds and opens apps from both, and is the only place with Work badges. At a glance can be moved to Work by choice.
- Setting up Work keeps the main Personal page, its dock and every position. Other Personal pages are saved and hidden, and return if Work is removed. Work apps pinned to Personal pages move to the Work home.
- The Work home starts with a GoreeCloud folder that lists the GoreeCloud apps installed in Work, and ranks its apps by Most used unless it received earlier pins.
- Pausing Work keeps both homes and shows a button to turn Work on. When Android confirms that the Work profile is gone, its home, dock, widgets, hidden apps and launch history are erased. Launch history of a removed profile is also forgotten when no Work home was set up.
- Home Editor has a Profiles button that switches between the homes. Launcher Settings can pause Work or remove only the Work home.
- With one profile, new Home pages stop at five. Layouts that already have more keep them.
- Work data is stored under separate keys and is never part of a Personal layout backup.
- Android 14 and earlier cannot name the profile type, so the setup asks for confirmation there. App locks, favorites and personalization remain Personal only.

## Unreleased — 0.20.23 (70) — compact menus and search

- App, folder, widget and default item menus show their actions as a grid of labeled icons that fills the panel. Less frequent actions open from the menu header. Touch targets stay at least 48dp, and screen readers get the full action name. Large text uses fewer columns.
- Choice lists have the title and close control on one line and no unused button row.
- Universal Search uses tighter rows and two columns for contacts and app shortcuts, so more results fit without scrolling.
- Web search uses a connected GoreeCloud Search server, or Startpage until one is connected. It opens the browser only when tapped and can be turned off. A server saved earlier stays connected, and an earlier choice to keep web search off is kept.
- Changing a ranked Home page, by menu or by dragging, first explains that ranking will turn off. Keep ranking leaves everything as it was.
- The Search Only and Apps Only Home layouts and their settings are removed. The saved Home pages, dock, folders and widgets are shown again. Older layout backups remain importable.
- Settings is the last Home Editor button. The editor header holds the shortcut editing control.
- Weather shows Fahrenheit by default. A Celsius choice made in an earlier build needs to be selected again.

## Unreleased — 0.20.22 (69) — frosted glass menus and search

- App, folder, widget and default Home item menus, choice lists, confirmations and other launcher pop-ups share one frosted glass surface in the light and dark themes, instead of an opaque sheet.
- Universal Search uses the same glass in all three presentations. Immersive search also reaches under the system bars. A full-page AI answer stays opaque for long reading.
- Home, the app drawer and Launcher Settings are softened behind an open menu, pop-up or search on Android 12 and later. Android can turn off window blur, for example in Battery Saver; launcher content is then still softened, the wallpaper is not, and the translucent surface keeps text readable. Earlier Android versions show the translucent surface without softening.
- Text, icon and warning colors on glass keep at least 4.5:1 contrast over any wallpaper color, checked by a unit test.
- Lists of choices mark the current one with a check only, instead of showing an icon beside some options.

## Unreleased — 0.20.21 (68) — free Home placement

- Home pages are one fixed grid shared by shortcuts, folders, At a glance, default folders and widgets. Any item can be dragged up, down, sideways and to another page. While dragging, open positions are outlined and the exact landing position is highlighted.
- Only the item being moved moves. Adding an app from the drawer, removing one, or changing the grid size no longer shifts the others. Dropping on an occupied position uses the closest open one; dropping on another shortcut of the same page still swaps the two.
- Widgets take a chosen width and height in grid cells, up to six on a page when space allows. Widget options add size and one-step position controls for people who do not drag. Earlier top and bottom widgets keep their place and binding.
- A slight finger movement during the hold no longer leaves an item stuck with only its menu open.
- Universal Search keeps Frequent, Recent and New/Updated filled while Android reports background app or profile changes, instead of emptying the lists first.
- At a glance shows original weather icons and a scene for the current condition. Movement lasts a few seconds each time it appears and is off when animations are off. The provider name is no longer on Home; attribution stays in Weather settings.
- Folders are frosted and show app names by default, with icons directly on the folder surface. Android 12 and later softens what is behind an open translucent folder. Explicit earlier choices are kept.
- Folder menus add columns, rows, app names, folder icon, sorting, window and search choices. They apply to every folder.
- Home Editor previews use a wider page shape and the real grid, including widgets, folders and At a glance.
- Layout backups include default item positions and folder rows. Older versions can reject backups that contain them. Widgets remain device-bound and are not exported.

## Unreleased — 0.20.20 (67) — dock and Home placement corrections

- A dock pin whose app is no longer available keeps its membership but no longer occupies an invisible position. New icons fill the visible gap instead of pushing another app to the next dock page.
- Dock pages are off by default. The dock is one page and a full dock declines new icons with an explanation. Pins saved beyond the first page are kept, are counted in settings and return when Dock pages is turned on. A previously chosen page count stays on.
- Remove the dock page indicator. Dock pages remain swipeable, and screen readers get the page position and direct page actions.
- When Dock pages is on, hold an icon at the left or right end of the dock to turn dock pages while dragging. Dragging along the dock no longer turns Home pages behind it.
- Dropping on blank Home space uses the closest open position on screen, and Move or Pin without a position joins existing shortcuts, instead of the hidden top-left position.
- When default content would push shortcuts off the page, empty rows fold first. Saved positions are unchanged and existing affected layouts recover without a reset. A page with no empty rows can still scroll.

## Unreleased — 0.20.19 (66) — founder device feedback

- Home wallpaper continues behind gesture navigation. Remove the opaque strip under the dock; three-button navigation keeps a soft fade for readable buttons. Navigation icons now follow the surface behind them, including the widget picker.
- Redesign app, folder and default-item menus: frequent actions in an icon row, app shortcuts with their own icons, a dimmed background, and ordering alternatives under More move options. All previous actions remain available.
- Redesign Launcher Settings as one flat, color-coded list with purpose icons, real switches for direct preferences and category navigation. Search, setting names and actions are unchanged.
- Replace the layout mode radio list with schematic previews in settings, Home Editor and setup.
- Weather keeps its reading while a menu is open instead of showing Unavailable. Reuse a recent approximate location, fall back to one up to 12 hours old, allow more time for a new one, and explain whether location is off, being found, or the service cannot be reached. No new permission, provider or stored location.

## Unreleased — 0.20.18 (65) — integrated workspace and settings candidate

- Allocate a new monotonically increasing version code rather than reuse the earlier signed Build 64 identity. This is a development candidate; exact-build qualification and compatible signing are required.
- Correct Home, drawer and dock placement, transparent wallpaper status bar, folder and widget actions, and four-control Home Editor.
- Consolidate Launcher Settings and Universal Search settings, retaining explicit web consent and protected OpenRouter credential entry.
- Automatic coarse-location weather with explicit opt-in; eight dock materials with Soft glass default.
- Stabilize Glance weather: leaving Home during a request, or a failed request, no longer blocks weather for the full 15-minute interval (bounded 60-second retry), and an unexpired reading stays visible, labeled cached, while location resolves or is unavailable. Add cancellation, retry-bound, superseded-ticket and cache-expiry regressions. No new permission, endpoint or persistence.
- Move individual members between user folders by drag or explicit accessible destination, and move default live folders between Home pages; placement follows page reorder and is included in portable layout backups. Older versions may reject backups containing the new fields.
- Correct open folders: draw the panel shadow behind the folder color instead of over it, removing the gray frame and hard-edged inner box. Translucent surfaces have no shadow. Add a rendered-pixel check of the default White panel.
- Documentation: record the founder decision that users enter their own SearXNG server; remove conflicting fixed-instance guidance. App behavior is unchanged.
- White folders with search and app labels off by default, opt-in two-line labels, ten surface styles, bounded opacity and portable preferences.
- Widget top/bottom and page movement preserves existing widget bindings; direct folder-member drag targets Home or dock. Unrestricted grid placement and actual wallpaper blur are not implemented.
- The prior exact application revision passed Android build, tests and packaging verification. Build 65 requires fresh hosted runtime, upgrade, accessibility/visual, signing and device qualification. No production release implied.

## Unreleased — 0.20.17 (64) — founder settings and folder references

- Native category landing page with searchable global settings, accessible grouped tonal rows, circular theme-colored glyphs, individual category navigation, explicit close and an all-settings route. Preserve existing actions and privacy controls. Group Universal Search settings in rounded theme surfaces.
- Distinguish compact anchored folders from expanded centered folders; larger expanded heading/grid, theme-aware surface, fixed accessible header actions and expanded pagination below the grid. Keep saved preferences, membership, filtering, launch gates and editing restrictions. Reference-inspired native layout only; no generated images, third-party artwork or promotional content. Actual visual and physical-device acceptance remain pending.

- Founder refinement: omit the redundant membership count from both folder headers, tighten the header/search/grid spacing, and verify visible fixture members, persisted membership, absent count, and search placement in emulator acceptance. No membership, editing, privacy or launch behavior changed. Exact runtime and visual acceptance pending.

- QA correction: the full API 36 motion run 49238425447 completed the reported interaction checkpoints but did not execute the compact/expanded folder scenario, although the artifact gate requires both screenshots. Execute the existing scenario in the full suite, preserve the default Home fixture and retain the focused removal/restart checks. Add a source-contract regression for both entry paths and captures. No runtime or permission changes; exact hosted acceptance and all 14 visual artifacts remain required.

## Unreleased — 0.20.16 (63) — physical-device feedback

- Restore wallpaper-backed Search Only Home, bottom search, full-viewport swipe-down Universal Search and long-press editor access without on-screen buttons. Preserve Standard workspace and approved editor preview geometry.
- Restore transparent/translucent wallpaper status protection instead of solid dark inset; retain navigation contrast. Remove Productivity as an implicit default while preserving explicit user preferences. Move folder actions and optional pagination above the app grid, size the viewport to actual rows, and put Apps Only pagination above its icons. Improve date/time Glance presentation.
- Refresh personal catalog on launcher callbacks and select ranked recommendations after excluding explicit pins, dock and hidden entries. Prefer actual app artwork if activity lacks an icon. Glance weather display defaults on, requests only a manually configured HTTPS Open-Meteo-compatible service with explicit save and rounded coordinates; no automatic location, fallback, new permission or portable location backup. Foreground requests are memory-throttled across visibility transitions; revocation clears cached state. Product-owned missing artwork and live weather service admission remain separate qualification work; no invented weather or icons.

- Bound Glance weather to one active transport worker with no queued requests. On visibility or consent cancellation, request off-UI-thread disconnect, reject stale response delivery and bound caller wait to 20 seconds. Synthetic transport tests cover response parsing, cancellation, disconnect and concurrent-request denial; actual platform interruption and live provider qualification remain pending.

## Unreleased — 0.20.15 (62) — Home experience redesign

- Wrap Standard home swipes in both directions using bounded virtual pager positions mapped to existing logical pages. Recenter only when settled, preserve saved shortcut/widget identities, dock geometry and indicator styling.
- Show wider neighboring Home Editor previews with a dominant selected card; loop editor previews for three or more pages.
- Full-screen two-column widget catalog with inset-safe scrolling and accessible add actions; retain static previews and explicit widget binding.
- Compact folder title/count row and accessible glyph actions; keep search, existing folder preferences and removal behavior.
- Seed fresh layouts with three pages and a centered main/default page. Existing layouts retain their pages and can explicitly add missing empty neighbors without dropping existing content. Keep primary page identity in backup and page remapping. Redesign both settings screens using the pinned GoreeCloud native theme, shared settings chrome, launcher category filters and separated local/connected search controls. Rework all twenty local wallpaper palettes and procedural compositions; browse five categories without changing catalog indices or applying anything automatically. Development candidate only. Hosted API 34/36 profile tests reached the search overlay with a blank query; synchronize fresh Universal Search input with actual focused editable node and exact query readback, preserving profile and rank assertions.

- Source-level visual-standard remediation: flatten both settings screens, replace the ambiguous launch chevron with an app-launch glyph, distinguish the general built-in collection from technology imagery and replace celestial art at the same three indices with rack, patch-panel and processor illustrations. Actual rendered visual audit and independent VFS acceptance remain required.

- Actual API36 synthetic screenshots exposed white navigation icons on light settings/wallpaper/widget surfaces and low-contrast white Home Editor header over a pale wallpaper. Apply dark system-inset scrims without changing workspace geometry, explicitly select light navigation glyphs and darken only the editor wallpaper backdrop. Select contrasting neutral preview backgrounds for translucent widget artwork without recoloring provider images. Re-capture actual renders before acceptance.

## Unreleased — 0.20.14 (61) — physical UI feedback

- Keep Universal Search Settings and Close inside the query field on all widths; Clear replaces the magnifier when text exists. Explicit Clear restores input focus after returning from search settings, using the dialog-local keyboard controller. Defer the focus request until after the disappearing Clear button is recomposed; retain runtime focus assertion. Hosted hierarchy confirmed actual EditText focus; correct acceptance selector to distinguish its unfocused description wrapper. Keep calculator assertion. Motion passed calculator/conversion, then observed truncated Wi-Fi input; synchronize each Universal Search Clear with actual blank focused editor and assert exact injected query before checking results, without retries. Hosted search and home transitions passed; editor acceptance now identifies the exclusive in-preview delete action by unique containment rather than assuming the Android accessibility selected flag is exported.
- Home Editor uses swipe navigation and compact indicators; delete is inside the active preview with existing confirmation/widget guard. Long-press reorder and accessibility actions remain.
- Drawer toolbar/search/categories precede profile chips, directly above results. Keep downward dismissal available from the relocated profile strip.
- Append ten original deterministic local wallpapers, preserving all prior indices and explicit apply behavior.
- Local compilation initially caught a shadowed accessibility selected property; explicitly qualify the semantics receiver without changing the selected app key. New development revision; exact runtime and physical acceptance required. No signing or publication implied.

## Unreleased — 0.20.11 (58) — qualification candidate

- Integrate Build 57 interface and search refinements, operator-selected SearXNG origin and device-local consent, automatic Home startup and profile-refresh stability, and shortcut-menu viewport isolation.
- Exact unversioned integrated tree `f40bf566d68d6de3981d2b55a40d855ff8facbe0` passed 191 JVM, 37 source-contract and six packaging-gate tests locally. Build 58 changes version metadata and requires its own exact-source qualification.
- The published stable remains v0.20.3 (50). The integrated candidate is not a signed release; full runtime, upgrade, production signer and physical acceptance remain required. Individual candidate test results do not qualify the integrated release.

### Historical December 7 baseline

Reviewed December 7, 2026. Current published stable: v0.20.3 (50). Integrated v0.20.5 (52) is the next corrective candidate, not a published release. The prior Build 51 runtime source c2183d4017cf6b17eec2ae3f85ddec056b029d9e passed automated acceptance. Build 52 changes version metadata only and requires exact-build qualification. This repository documents implementation evidence; governing project decisions remain in OpenCloud. No credentials or private operational records are included.

## Unreleased — 0.20.5 (52)

- Dec 7: allocate a strictly newer corrective version code (52) rather than reuse Build 51; existing application behavior unchanged. Exact new build checks pending.

- Dec 6: removed the persistent AI Support configuration footer and its divider from Universal Search; retained dedicated settings and query-specific results. Updated source and motion regressions.
- Dec 5–6: explicit 4/5/6 dock capacity, occupied-slot spacing, independent dock icon size/labels, draft dock management and appearance; home page names/default page and workspace edit protection.
- Dec 5–6: explicit onboarding wallpaper application with outcome validation, profile-aware drawer and local home shortcuts, conservative older-Android profile labels, profile lifecycle handling and portable backup exclusion of related-profile identities.
- Dec 5–6: local discovery improvements, startup qualification and APK packaging provenance. No production signing or publication implied.

Evidence: [Android verification](https://github.com/GoreeCloud/launcher/actions/runs/47653593229), [focused acceptance](https://github.com/GoreeCloud/launcher/actions/runs/47653593135), [synthetic upgrade](https://github.com/GoreeCloud/launcher/actions/runs/47653593209), [full motion](https://github.com/GoreeCloud/launcher/actions/runs/47653593152). All eight jobs passed.

## Published — 0.20.3 (50)

[Release](https://github.com/GoreeCloud/launcher/releases/tag/v0.20.3). Existing stable home, dock, drawer, widget, layout recovery, notification badge and Universal Search capabilities. Retain existing release history and signing identity. Earlier development notes remain in [README](../README.md).
