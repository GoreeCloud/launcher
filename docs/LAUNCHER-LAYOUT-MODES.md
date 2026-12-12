# Launcher layout modes

Three first-party Home presentations share the same persisted preferences and guarded app-launch path. Standard is the migration default for installations without a mode preference.

| Mode | Presentation |
| --- | --- |
| Standard Mode | Saved Home workspace, folders, widgets, optional dock and app drawer |
| Search Only Mode | Search entry with settings and editor access; no workspace or idle app recommendations |
| Apps Only Mode | Automatically paginated visible catalog; alphabetical app ordering, no separate drawer or dock |

## Operation

Choose the mode in Home Editor, Launcher Settings > Home screen, or the Setup Wizard > Home layout step. In the editor and settings the selection is a draft until Save. In setup it is a draft until Finish. Cancel does not change the stored mode. Existing layout editing lock applies to the selector. Alternative Home presentations provide direct settings and editor controls.

The portable launcher_layout_mode preference accepts only standard, search_only and apps_only. Missing or invalid runtime values use Standard. Restore validation rejects unsupported values. Standard page membership, sparse positions, dock, folders, hosted widget assignments and default-item visibility preferences are not overwritten by mode switching. Home Editor in an alternative mode explicitly edits the saved Standard layout. Its active preview opens explicit Standard editing; the editor and workspace editing surface use a dark background with matching system bar icons to keep white controls readable. The radio choices expose a selectable group.

Apps Only uses the current visible personal and Android-permitted related-profile launcher entries; hidden entries and inaccessible related profiles are excluded. Launches continue through existing app-lock and profile checks. Screen width and font scale determine usable capacity. The page count is independent of the saved Standard workspace limit. Next/Previous controls complement horizontal swipes. Page selection is retained when returning from settings, clamped when the catalog shrinks, and reset by an Android Home request. Manual app order, persistent Apps Only positions, and Apps Only folders are not implemented. Search Only opens existing Universal Search and suppresses its blank-query suggestions, without changing opt-in provider or history preferences.

## Verification

Six JVM test methods exercise mode validation, setup and backup round trips, drawer gesture policy, and complete pagination of 501 entries. Source contracts assert separation from Standard workspace and drawer. Disposable-emulator acceptance covers setup selection, settings/editor transitions, absence of idle suggestions, typed search, pagination, restart and Standard layout preservation. Runtime acceptance remains unverified until run successfully. Previous pushed revision bcab039 passed Android, upgrade, setup, interactions, and API 34/36 profile checks. API 35 reached work-profile launch and search but failed when selecting Home ranking (job 150649945702, Missing Most used). The disposable regression now explicitly uses settings search, requires the ranking dialog and reads back the selected preference before retaining the existing rank/geometry assertions. This eliminates reliance on settings-list scroll position; the actual failure cause and runtime resolution remain unverified.

No new permissions, dependencies, network calls or credential handling. Native GoreeCloud UI theme remains in use. No additional MIPS service integration or formal release qualification is claimed. The local changes are based on bcab03960b52f946f10a325c7139c168e35701cf. Canonical governance access restored December 12, 2026 through the documented scoped OpenCloud interface. Local Gradle verification completed successfully: 225 JVM tests, zero failures or skips, including six layout-mode tests, and Android lint. Hosted exact-commit and physical acceptance remain required. No merge, signing or personal-device mutation is authorized by local evidence alone.

Hosted 39a96d4 Android and API36 setup passed; API34/35/36 profile jobs all reached correct-profile app launch and search, then failed at the ranking dialog. Their hierarchy showed identical exact search input and result labels. Use a strict prefix query and exact row title, keeping the one-result, dialog, persisted preference and existing ranking/geometry assertions. This is a test-only correction; runtime requalification is required. The earlier API35 failure on bcab039 remains a separate observation.
