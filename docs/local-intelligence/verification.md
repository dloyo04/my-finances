# Release checks for local intelligence

Use fictional data. Start with two profiles, one USD account in each and a VES account in the active profile. Snapshot ledger count and balances before each case. Never use an actual account statement for the first trial.

| Entry point | Check | Expected |
| --- | --- | --- |
| Settings → Inteligencia local | Install a corrupt, truncated or wrong model file; cancel an install | No model activates; no partial file is left |
| Settings → Inteligencia local | Install the pinned Qwen pack; activate; run synthetic probe in airplane mode | Actual model returns a coherent 12 USD expense, elapsed time and backend; no movement |
| Settings → Inteligencia local | Repeat for Gemma on adequate hardware | Independent outcome, no automatic switch or cloud fallback |
| Quick entry | Type a previously confirmed merchant, then a new one | History first; optional local category suggestions are advisory and scoped; selection requires a tap |
| Glyph voice | Hold, speak a clear expense, release | Recording then processing; a valid draft appears in Por confirmar. Incorrect model output must not override clear amount, currency or kind |
| Glyph voice | Deny microphone permission, disable model, use an ambiguous or canceled capture | No unexpected posting; basic/manual mode remains usable |
| Por confirmar | Import a clear CSV, PDF and screenshot for same account | Preview only; cross-profile account or currency mismatch blocked; review/save one row at a time |
| Por confirmar | Import malformed/oversize/ambiguous document and repeat an already imported row | Refusal or explicit review; no duplicate confirmed ledger entries |
| Glyphs (when using the integrated branch) | Stage a statement without posting a bank notification, save or discard all drafts | HOLD until all pending drafts are gone; VAULT only after an actual ledger write |
| Privacy | Enable hiding sensitive amounts; switch profiles and reopen pending draft | Preview masked; no access to another profile's strict draft |

Build and test on the repo's Android SDK/Gradle versions:

```bash
./gradlew :shared:ingestion:testAndroidHostTest :feature:quickentry:testAndroidHostTest :androidApp:testDebugUnitTest
./gradlew :androidApp:assembleDebug
```

For device performance, record APK bytes excluding model packs; model file bytes and cache separately. Measure cold and warm model response with five synthetic requests, app PSS memory, generation errors and fallback on an ARM64 low-memory device and a Nothing Phone (3). Model accuracy depends on the actual weights: test explicit numbers, Venezuelan terminology, spoken numbers, relative dates, refunds, transfers and ambiguous requests. A valid JSON response is not proof of semantic correctness. OCR must be compared with the original row count and amounts; an unrecognized layout requires CSV or a bank-specific adapter.

No release is considered verified until physical Android checks pass. Jev/Kev remain intentionally outside this delivery.

## Current verification record

The integrated Glyph + local intelligence tree passed 57 focused JVM tests (21 original and guard-focused ingestion tests, 13 visual document parser tests, five statement draft mapping tests, eight Quick Entry tests, four atomic model installer tests and six Glyph renderer tests). Tests were compiled with Kotlin 2.3.10, real project domain classes and Android SDK 37 where needed. The Android model adapter was separately compiled against the real LiteRT-LM 0.20.1 AAR; the document adapter against the real bundled ML Kit 16.0.1 APIs. Actual model execution, OCR instrumentation, the full APK and device behavior remain unverified until the full build and hardware tests complete.
