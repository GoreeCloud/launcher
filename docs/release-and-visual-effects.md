# Release and visual-effects qualification

## Signing decision gate

The installed preview uses the development certificate; it is not a production-signed release. Do not replace that certificate blindly, uninstall the user's app, or copy a private key into the repository, CI logs, OpenCloud documentation, or shared artifact folder.

Before a production release:
1. Inventory approved signing and recovery mechanisms without reading or exporting private key material. Select a per-app, securely retained production signing key and an encrypted, tested recovery procedure.
2. Evaluate the Android update signing lineage for the installed development certificate and intended production certificate on disposable devices. Older Android versions may require a different migration plan. A separate package ID is an alternative, not an in-place upgrade, and needs a user-approved layout export/import and widget rebind plan.
3. Use a protected build workflow; verify signed APK package ID, monotonic version code, signer/lineage, permissions, SHA-256, tests, lint, upgrade and recovery. Publish only the signed APK and sanitized manifest/checksum. Never publish signing secrets.
4. Treat the existing debug-signed artifact as a preview until signing and non-destructive upgrade/recovery are verified.

Reference: https://developer.android.com/studio/publish/app-signing

## Frosted glass

Keep the existing translucent gradient fallback for arbitrary system wallpapers. Android 13 restricts wallpaper pixel access and Android 14 normally throws SecurityException for getDrawable. Do not request broad storage access, screen capture or accessibility services for cosmetic blur.

A real blur path for explicitly selected launcher-owned local wallpaper assets can be prototyped with an in-memory downsampled render, then validated for alignment, memory and motion performance. Android 12+ cross-window blur is optional and device/system-state dependent; a cross-window effect is not equivalent to blurring a dock inside the existing home window. Explore it only for appropriate separate surfaces, with a contrast-preserving fallback. Do not label the current gradient as actual blur.

References:
- https://developer.android.com/reference/android/app/WallpaperManager
- https://source.android.com/docs/core/display/window-blurs

## Widget compatibility

Expand the disposable interactive widget fixture to cover provider-declared resize constraints, configuration activities, two independent slots, unavailable providers, and resize without changing shortcut icon sizes. Verify tap delegation, canceled removal and exact-target removal across API levels and physical hardware. Preserve existing bindings and avoid changing personal widgets during automation.
