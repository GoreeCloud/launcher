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

## Founder-directed stable-release freeze — December 1, 2026

No new capabilities until the first official stable build is qualified. Retain the
accepted drag behavior and existing home/search layout. Prioritize the default-home
failure reported on the physical phone, notification badge consent and reliability,
layout preservation, and recovery. Treat optional folder grouping and advanced
extraction as previews until their real gesture tests pass; if they cannot be
qualified, defer them in an explicit reviewed release change rather than silently
skip their tests. Keep the current development branches intact while exact-head CI runs.

Release approval checklist (all required for a stable designation):
- [ ] Exact protected-main source and release tag; successful Android and motion checks.
- [ ] No unresolved release-blocking crashes, data loss, privacy or accessibility regressions.
- [ ] Physical-device Home-role selection, persistence after returning Home and reboot,
      and reverting to the previous launcher without data loss.
- [ ] Physical badge Count/Dot/Off, permission denial/revocation, home/drawer/dock,
      and preservation of work/personal profile separation; no notification content stored.
- [ ] Accepted home/drawer gestures, folder behavior within the release scope,
      PIN gate, keyboard/search sizing, and accessible navigation.
- [ ] Non-destructive migration from the installed development APK or an explicitly
      approved, tested alternative; layout export/import, widget rebind and recovery drill.
- [ ] Non-debuggable release build, exact package/version, approved signing identity
      and tested protected key recovery. Never distribute the development certificate
      as production or use unsigned APKs as installable releases.
- [ ] Independently verified signed APK checksum, source/tag, release notes,
      OpenCloud readback and owner acceptance. No automatic phone installation.

The existing production-signing decision gate above remains authoritative.
Do not generate or rotate keys blindly. For a packaging check on the authorized
build host (candidate versions are allowed; this is not release approval):

```sh
gradle :app:testDebugUnitTest :app:assembleRelease :app:lintRelease
python3 tests/release_gate.py app/build/outputs/apk/release/app-release-unsigned.apk \
  --build-tools "$ANDROID_HOME/build-tools/36.0.0" \
  --version-code EXPECTED_CODE --version-name EXPECTED_NAME
```

For final artifact verification, pass the signed APK and add
`--production-cert APPROVED_PUBLIC_SHA256` with the approved certificate
fingerprint (not private key material). A final version name must be numeric
major.minor.patch, and the development fingerprint is rejected. This check does
not validate signing lineage, physical upgrade, or substitute for release approval.

### Signing compatibility safeguard

Disposable certificate laboratory: a v3 rotation starting at API 28 verified
with the new signer on APIs 28–37, but with the old signer on APIs 26–27.
Full-range verification reported only the newer fingerprint. Consequently the
production preflight checks the full range and each supported signature-scheme
boundary (minimum SDK, API 24/28/33 when applicable). A legacy fallback to an
unapproved signer fails. This was static APK verification, not an on-device
upgrade or a recovery drill.

The current minimum SDK is 26. Do not silently drop Android 8/8.1 support,
retain a development key as a production fallback, or uninstall an existing
preview. Evaluate an explicitly approved migration strategy first; for example,
a production-only signing identity with validated layout migration on older
devices and a compatible signing lineage for supported modern devices. Test
the actual upgrade, rollback and encrypted key recovery on disposable hardware
before owner acceptance. Never transfer actual private keys into CI or source.
