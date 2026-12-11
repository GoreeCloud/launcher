# Release runtime dependency evidence

| Document control | Value |
| --- | --- |
| Internal document revision | rev.3 |
| External document version | 1.0.0 |
| Last edited | 2026-12-11T11:19:20+00:00 |
| Scope | Offline source inventory and optional APK marker reconciliation |
| Status | Development tooling; not release approval |

Use the reviewed exact source checkout and an already provisioned Gradle/Android SDK/cache. This opt-in task resolves releaseRuntimeClasspath only, including transitive selected Maven components and constraint relationships. It refuses unresolved dependencies and existing output paths. No APK is built, signed or installed; no network is requested by the tool in offline mode. Gradle still executes reviewed project build configuration. Do not run arbitrary unreviewed build scripts.

```sh
gradle --offline --no-daemon -I tests/export_runtime_graph.gradle \
  -Dgc.graph=/absolute/private/new-runtime-graph.json :app:gcExportRuntimeGraph
python3 -m unittest discover -s tests -p 'test_runtime_inventory.py'
python3 tests/runtime_inventory.py /absolute/private/new-runtime-graph.json \
  --source EXACT_40_CHARACTER_CHECKOUT_SHA --version VERSION_NAME \
  --markers /absolute/private/apk-preflight.json \
  --output /absolute/private/new-runtime-inventory.cdx.json
```

Omit --markers if no independently verified APK preflight exists. Pin and record exact checked-out commit/tree, Gradle version, SDK, graph digest, artifact and workflow provenance separately; the supplied source label is not a cryptographic attestation. The output is a CycloneDX 1.5-shaped source inventory, not a guarantee of the exact packaged software bill of materials. Non-constraint edges populate dependency relations; raw graph retains constraints. Non-Maven external components and duplicate coordinates fail closed. Marker mismatches or missing mapped coordinates return status 2; unresolved markers remain explicitly counted even when mapped coordinates agree. Do not interpret exit zero as release authorization, complete package coverage or absence of vulnerabilities. Retain reports privately, with no credentials or personal data. Compare with independently verified artifact bytes, assess native libraries and other untracked code, review licensing and provenance, and perform a current Wardveil-governed vulnerability assessment. No new remote service or alternative cybersecurity authority.

Validation: nine Python fixture tests passed locally; the offline graph task on the protected main source resolved the release classpath successfully. A separate exact Build 58 graph and hosted APK were used for reconciliation (99 external components, 51 matching mapped markers, one unresolved marker); advisory screening is separate evidence. Hosted checks and schema/tool interoperability qualification remain outstanding. No runtime or release change.

## Hosted verification

The Android verification workflow runs the inventory fixture tests after normal release packaging, resolves the already provisioned release classpath offline, compares APK markers and emits a separate short-retention evidence artifact. Mismatches fail the job; unresolved markers remain explicit limitations. The existing unsigned APK archive contract is unchanged. The workflow does not query an advisory service, sign an APK or approve a release. Exact-head hosted execution and schema interoperability still require verification.


## Build 59 consolidation

Reuse the PR62 inventory workflow on the modernization branch. The exact known project :gc-ui-compose is now represented as a distinct source library in the CycloneDX inventory, with upstream commit as version and MIT attribution. Its pinned source module integrity is verified before inventory generation. Unknown internal projects, spoofed coordinates and unsupported external components still fail closed. Report external and internal components separately; retain actual relationship edges. CI uses the current package and exact checkout/tree, not the prior Build58 artifact. Build59 version 0.20.12 is a draft qualification candidate, not a signed or approved release.
