# Native folder capabilities

## Comparative audit (2026-12-12)

Public reference material only; no proprietary Nova code or APK inspection:
- Nova FAQ: https://novalauncher.com/faq/ — Home drag-to-create and drawer groups.
- Nova release notes: https://novalauncher.com/beta/long/ — folder scrolling and historical options.
- Nova site: https://www.novalauncher.com/ — drawer folders and customization.
- Historical folder appearance coverage: https://mashtips.com/guide-nova-launcher/
- Historical first-app gesture behavior: https://www.androidcentral.com/nova-launcher-review
- Historical window styles and shapes: https://www.androidauthority.com/nova-launcher-6-0-893622/

This is a documented feature audit, not an exhaustive current-version physical-device comparison.
No proprietary implementation, assets, trademarks as UI branding, or backup import formats are reused.

## Native implementation

Launcher Settings > Folders:
- Folder appearance: grid, first app icon, stacked icons, or generic folder symbol; rounded, circle, square shapes; theme, dark or light icon surfaces; folder title and app label visibility.
- Folder window: two to five requested columns, constrained by available width and font scale; floating or expanded window; vertical grid or horizontal pagination with explicit navigation controls; saved, alphabetical, local most-used or most-recent ordering.
- Both user-created Home folders and live GoreeCloud/Productivity folders use the same preview and browsing components.
- White is the default surface; explicit theme and dark preferences remain supported. App labels inside folders are hidden by default; the App labels control in Launcher Settings > Folders > Folder appearance enables them. Folder search is off by default and can be enabled under Launcher Settings > Folders. Search restricts results to visible installed members. Open first app uses the existing guarded app-launch path. First-app icon is a presentation setting, not a gesture remapping.
- User-created folders can be dragged between sparse Home cells; a long hold opens an anchored context menu. Long-press a member to remove its shortcut or move it to Home/dock; an empty folder is removed rather than storing an invalid empty membership. Installed apps remain untouched. Existing folders accept deliberate hover drops independently of the preview new-folder creation switch. Existing manual edit, reorder, move and confirmed removal remain available. Live folder membership remains automatic. No new permissions, app usage access, network services or dependencies.
- Layout backup validates and preserves the new preferences; sorting and filtering never rewrite membership.

## Deferred or incomplete

Cross-window member drag-out, draggable default/live folders, dock and custom drawer folders, folder-specific gesture bindings, per-folder independent appearance, custom image/pack folder art, opacity sliders, open/close animation choices and comprehensive physical-device parity are not implemented in this revision. These require gesture precedence, layout compatibility, recovery and accessibility qualification. Folder search and explicit first-app access are native alternatives, not claims about Nova's current search capabilities.

Local and hosted evidence must be linked to the exact commit before qualification. Build 60 is a development candidate; no release designation.


## Direct member movement — December 21, 2026 development candidate

User-created folders use an in-window panel with the same safe-area compact/expanded placement. A stationary hold opens the member action menu on release. A deliberate hold-and-drag closes the panel and continues in the launcher-owned drag stream, allowing a member to be placed on the current Home page or dock. Source membership is unchanged until the existing atomic shortcut placement transaction succeeds. Cancel, stale membership, locked layouts and rejected/full destinations leave the saved layout intact. The last member dissolves the empty folder; no installed application is uninstalled. A deliberate centered hover over a different user folder transfers membership in the same preference edit. Direct drops without the hover, self drops, duplicate/full destinations and stale membership are rejected. A source folder with no remaining members dissolves; source and destination positions otherwise remain unchanged. Live companion folders are not transfer targets. Their own automatic membership remains unchanged. The companion folder's Move page action changes its Home page without moving other shortcuts or GoreeCloud Glance; explicit placement survives restart/page reorder and portable backup, and removal of that page returns it to Main home. Moving it back to Main home restores the default. Older APKs may reject newly exported placement fields. Members also offer a Move to folder action when an eligible user folder exists, including on another Home page. A bounded chooser identifies each destination by folder name, page and position, filters duplicate/full/self/ambiguous targets and reuses the same guarded commit. Cancel keeps both folders unchanged. Live companion folders retain modal dialogs and are not draggable. Underlying workspace semantics are hidden while the user-folder panel is open. Runtime pointer, accessibility focus, keyboard and real-device acceptance remain required.


## Folder materials — December 21, 2026 development candidate

White remains the default, with 100% opacity, app labels hidden and search disabled. Existing theme/dark/light IDs are preserved. Ten global appearance presets: White, Theme surface, Dark, Frosted, Soft glass, Lagoon, Lavender, Rose, Sand, Mint. Surface picker has a live synthetic preview, 80–100% opacity controls and Apply/Cancel. Changes affect user and companion folder thumbnails and panels using a single local renderer, not folder membership. Frosted/Soft glass have an additional 90% material multiplier; gradients and edge highlights simulate the finish, not actual wallpaper blur. Bounded opacity reduces contrast risk; physical contrast and large-font validation remain necessary. New preferences are validated in portable layout backups; older APKs may reject backups containing new keys or enum values. No permissions, network, dependencies or wallpaper capture. Per-folder colors and arbitrary custom RGB remain future enhancements.


## Label readability refinement

Reviewed the exact earlier dock revision's synthetic folder screenshots (run 50790314308): closely packed single-line labels in the compact three-app folder. When labels are enabled, folder members reserve two centered lines, 5dp horizontal insets and 4dp icon-to-label separation. Tile height reserves the selected icon size and two scaled 16sp lines, with compact/expanded minimums; responsive columns use a wider minimum. Home, drawer and dock sizing are unchanged. Full app labels remain available through accessibility semantics. New screenshot and large-font runtime qualification required.


## Founder preference — December 21, 2026
App labels inside both user-created and default companion folders are off by default. The existing global App labels preference is opt-in, under Launcher Settings > Folders > Folder appearance. An explicitly saved true or false value remains authoritative, including portable backup restoration; absent or malformed values use false. Folder names and accessibility descriptions remain available; Home, dock and drawer labels are unaffected. Enabled labels retain the two-line readability refinement. No new permission, backup field or dependency.
