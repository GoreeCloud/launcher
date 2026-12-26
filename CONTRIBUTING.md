# For contributors

This applies to people and to assistants. The founder of GoreeCloud decides about features, releases and everything that is seen on the screen.

## Where things are

- `app/`: the launcher, Kotlin and Jetpack Compose. `HomeActivity.kt` draws Home; the rules beside it (`WorkSpace`, `HomePages`, `HomeGrid`, `LayoutBackup`, `TipGuide` and others) have no Android screen and have tests.
- `vendor/gc-ui/`: GoreeCloud UI, unchanged. Colors come from there; do not edit the generated files.
- `qa-fixture/`: a small app that plays the part of other apps in tests.
- `tests/`: checks of the source, and tests on emulators. `tools/wallpapers/`: the scenes of the wallpapers.

## Rules

- Saved layouts survive. A key that is stored keeps its name and meaning, or gets a tested change.
- Work and Personal never mix. Nothing of Work goes into a layout file.
- Everything essential works without an account, a network or AI. No analytics, no ads. A new permission or address needs a decision first.
- Any other app may call what is open to it. Check what arrives, and trust only what Android confirms.
- Every action works without a gesture and with a screen reader. Motion can be off. Touch targets are at least 48 dp.
- New screens and icons need approved drawings before they are built.
- No secrets, private screenshots or family data, neither in files nor in the history.

## Checks

```sh
python3 tests/source_contract.py
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The tests on emulators (`motion_smoke.py`, `upgrade_smoke.py`) change the phone they run on. Use a disposable emulator only.

A change comes as a pull request with its own test. All nine checks pass on exactly that version before it is merged. A test is never made weaker to pass. Say what was tested, on what, and what was not.
