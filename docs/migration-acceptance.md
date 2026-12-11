# Launcher migration and physical acceptance

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | 1.0.0 |
| Last edited | 2026-12-11T04:50:23+00:00 |
| Status | Read-only preflight and manual acceptance procedure; not release approval |

Before touching the physical device, obtain owner-approved device scope, exact installed package/version and signer, independently recorded artifact hashes, verified recovery evidence and the approved production public certificate. Keep the current launcher and its data intact. An observed certificate does not establish approval or key custody. Never expose a private key or personal layout, credential, app list or notification content in public evidence.

Use two independently verified local standalone APK files:

```sh
python3 tests/migration_preflight.py \
  --installed-apk INSTALLED_APK --candidate-apk SIGNED_CANDIDATE \
  --build-tools VERIFIED_SDK_BUILD_TOOLS --target-api DEVICE_API \
  --installed-sha256 VERIFIED_INSTALLED_DIGEST \
  --candidate-sha256 VERIFIED_CANDIDATE_DIGEST \
  --production-cert APPROVED_PUBLIC_CERT_SHA256
```

The preflight checks exact APK hashes before and after inspection, package metadata, target API, non-debug/test-only flags, single signer, version monotonicity and candidate approved signer across supported signature boundaries. It rejects an identified split APK, but cannot establish complete installed split-set membership from a standalone file; stop for split installs and verify package-set compatibility separately. A same-signer result is metadata compatibility only. A mismatched signer requires independently verified lineage/capability or an approved alternative migration; never uninstall to bypass it. A nonzero result blocks migration. No installation, signing or secret access is performed.

## Owner-controlled physical acceptance

1. Verify available storage, battery, Android API, current Home role and installed version/signing identity without exporting personal content. Record only sanitized device/API and pass/fail evidence.
2. Verify local recovery copy and explicit layout export in app UI. Preserve current launcher; note excluded secrets, Android Keystore and widget bindings. Validate recovery on a disposable fixture before relying on it. Do not claim full-device backup.
3. Require protected signing, exact signed package checks, approved upgrade path, recovery evidence and owner permission for actual installation. No force downgrade, clear-data, uninstall, root, shell role grant or key rotation.
4. After owner-approved update, verify Home-role selection and persistence across restart, switching back to previous launcher, first-run behavior, layout and dock, folder/shortcut header stability, widgets and rebinding, keyboard/search, PIN, notification Count/Dot/Off and permission revocation, personal/work isolation, accessibility and local recovery. Do not test destructive actions on family data.
5. On failure stop, preserve the installed app and evidence, switch Home role through system settings if needed, and use the approved recovery path. An older APK cannot automatically replace a higher version code. Never force an insecure downgrade.
6. Record exact source/tag, artifact digest, observed signer, test date/API and individual outcomes. Stable release requires all independent physical, recovery, signing, security and owner acceptance gates. Anchor is distinct.

## Current verification

Published Build50 checksum and signature-boundary inspection passed with its observed public certificate. Build58 unsigned packaging artifact was correctly rejected by apksigner; same-version Build50-to-Build50 check returned blocked_version_not_increasing. Neither test constitutes actual production update acceptance. Existing Build58 hosted synthetic upgrade test passed, but does not use production keys or a physical device. Keep candidate and main unchanged during this separate tooling qualification.
