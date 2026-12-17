# Runtime workflow trigger coverage

The Android verification workflow runs for every pull request. Focused setup/profile, full motion and synthetic upgrade acceptance additionally run on pull requests changing app, vendored GC UI, QA fixture, root Gradle settings/build/properties, wrapper or test sources, and their own workflow. They retain manual dispatch for explicit qualification. This prevents the previous vendor-only omission (PR #76 required manual dispatch despite a changed native theme) and covers helper imports and shared build configuration.

The source-contract test checks the three explicit trigger sets, with no negative glob exceptions. Workflow syntax is validated independently with actionlint. Job commands, runner permissions, timeouts, matrices, emulator assertions and artifact checks are unchanged. GitHub path filtering is provider-dependent (including large-diff limits); verify the eight exact-revision jobs and explicitly dispatch any absent workflow before admission. A docs-only edit intentionally does not automatically consume all runtime runners. Passing this contract does not prove emulator success or release readiness.

Rollback: review a revert of the isolated workflow/test/doc change; retain explicit dispatch and all release gates if reverting.
