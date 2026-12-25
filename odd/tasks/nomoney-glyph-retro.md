# NoMoney — Retro Hardware Glyph replacement

## Spec

Replace the currently shipped volumetric Glyph animations (not an additional theme) with the 11 agreed Retro Hardware designs. Include the visual catalogue and use-case documentation. The financial ledger, manual entry and voice parser are outside the scope of this slice.

## Tasks

- [x] Preserve the approved artwork as editable 25×25/489-LED frames and catalogue.
- [x] Replace the existing renderer with a deterministic frame atlas and native 12-bit PWM mapping.
- [x] Bind recording, processing, draft, saved, error, bank, pending, budget, goal and due signals to existing flows.
- [x] Keep HOLD tied to persisted unresolved drafts, and allow all 11 states in Settings previews.
- [x] Add renderer tests and update pending draft lifecycle regression.
- [ ] Run the full Android build and verify on Nothing Phone (3).

## Verification

Pure renderer compiled with Kotlin 2.3.10 and JUnit 4.13.2 in an isolated JVM. The Gradle wrapper download failed in this environment, which also has no Android SDK; the Robolectric regression and physical device run remain unverified. A draft PR is appropriate until device verification. The user controls the merge.
