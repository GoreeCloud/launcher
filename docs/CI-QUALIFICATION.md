# Runtime workflow trigger coverage

> Internal document revision: rev.1 (first controlled baseline) · External document version: 1.0.0 · Last edited: 2026-12-29T23:14:33+00:00

The Android verification workflow runs for every pull request. Focused setup/profile, full motion and synthetic upgrade acceptance additionally run on pull requests changing app, vendored GC UI, QA fixture, root Gradle settings/build/properties, wrapper or test sources, and their own workflow. They retain manual dispatch for explicit qualification. This prevents the previous vendor-only omission (PR #76 required manual dispatch despite a changed native theme) and covers helper imports and shared build configuration.

The source-contract test checks the three explicit trigger sets, with no negative glob exceptions. Workflow syntax is validated independently with actionlint. Job commands, runner permissions, timeouts, matrices, emulator assertions and artifact checks are unchanged. GitHub path filtering is provider-dependent (including large-diff limits); verify the eight exact-revision jobs and explicitly dispatch any absent workflow before admission. A docs-only edit intentionally does not automatically consume all runtime runners. Passing this contract does not prove emulator success or release readiness.

Rollback: review a revert of the isolated workflow/test/doc change; retain explicit dispatch and all release gates if reverting.


## APK footprint evidence

The release preflight now measures archive bytes, total uncompressed ZIP entry bytes, root DEX compressed/uncompressed bytes and entry count using the existing bounded ZIP inventory. It reports MEASURED_NO_REVIEWED_BUDGET unless all three independently reviewed positive limits are supplied through --max-apk-bytes, --max-unpacked-bytes and --max-dex-bytes. Exceeding any supplied limit fails preflight. The existing CI invocation records measurements without asserting a passing budget until a product-specific plan is reviewed and integrated.

The published 0.20.3 build 50 APK (SHA-256 76e3e0f49e456d1c18ac2967673257f142b795736e8f778eae8a3cdf49052ad1) was measured offline: 9,537,406 archive bytes; 26,449,305 uncompressed entry bytes; 25,733,660 uncompressed DEX bytes; 8,871,608 compressed DEX bytes; 125 entries. These are historical baseline observations, not performance budgets or a reason to remove required features. ZIP sizes are not installed storage, RAM, or runtime speed. Review footprint changes alongside startup, frame stability, memory, battery, correctness, security and physical-device acceptance. No runtime optimization or Stable admission follows from this check alone.
