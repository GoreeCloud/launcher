# Launcher repository engineering guidance

Scope: this repository and its descendants. GoreeCloud founder retains final engineering and release authority. Follow current authorized governing records; this public summary does not grant access or replace policy.

## Architecture and sources

- Native Android Home application, Kotlin and Jetpack Compose, minimum API 26. Entry point and presentation in HomeActivity; focused layout, search, credential and recovery contracts in app/src/main/java/com/goreecloud/launcher. Keep Android profile identities, sparse layout positions, existing preference keys and Home role consent intact.
- Shared UI: pinned unmodified upstream Compose library in vendor/gc-ui/gc-ui-compose, canonical tokens and source locks. Verify provenance and regenerate resource bridge through tests/gc_ui_tokens.py; do not independently edit generated tokens or invent upstream versions.
- GitHub owns source and CI; OpenCloud is the governing document/artifact authority; Plane owns tasks and projects. See docs/INTEGRATIONS.md and docs/PROVENANCE.md. Consult applicable current governing documents in the authorized private scope; never put private records or credentials in this repository.

## Development and validation

Use JDK 21, Gradle 9.4.1 and Android SDK 37.1 with qualified toolchain. From repository root:

```sh
python3 tests/gc_ui_tokens.py --check
python3 tests/source_contract.py
python3 -m unittest discover -s tests -p 'test_*.py'
gradle :gc-ui-compose:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
gradle :app:assembleRelease
python3 tests/package_notices.py app/build/outputs/apk/release/app-release-unsigned.apk
```

Follow the current workflows under .github/workflows for exact packaging, inventory and runtime acceptance commands. Run motion, focused and upgrade tests only on explicitly admitted disposable emulators, using synthetic fixtures and the existing guard arguments. Device smoke requires a separately authorized test device. Do not clear real app data, change a real Home role, grant privileges, export personal data, or uninstall an installed release to force migration. Preserve assertions and report actual failures, skips and revision identity.

## Boundaries and completion

- Keep ordinary Home functions local and usable without account or AI. Preserve explicit consent, profile scoping, backup exclusions, encrypted credential boundaries, bounded document access and opt-in network actions. Do not introduce network access, permissions or new providers without scope and security review.
- Assess all six MIPS using current platform contracts; do not equate local safeguards or source existence with operational integration. Do not invent cryptography.
- Preserve canonical license texts, attribution, source locks and dependency evidence. No secret material, private screenshots or family data in public history or artifacts.
- Use isolated changes, normal pushes, protected reviewable PRs, exact-revision CI and readback. Do not self-approve independent review, bypass branch protections, rewrite history or merge without required gates.
- Never sign using unapproved identities, expose credentials, reuse consumed signing authorization, publish an unsigned artifact, or claim Stable/Anchor from compilation or CI alone.
- Done means declared behavior works, regression and security checks pass, evidence and documentation are updated, and required approvals are present. Distinguish source implementation, hosted tests, merge, signed release, physical installation and live acceptance. Preserve the working release and recovery evidence until replacement is qualified.
