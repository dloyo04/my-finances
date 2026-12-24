# Local financial intelligence foundation

## Scope
- One read-only engine contract for Gemma and Qwen; model packs optional and no external network inference. The runtime and actual weights must be selected and benchmarked separately. Jev/Kev are deferred.
- A usable zero-download baseline: history-based category suggestions, conservative spoken expense/income drafts, and statement CSV import into a review-only queue.
- All amounts remain exact decimals, account/currency/date and category candidates are validated, no automatic ledger writes. Ambiguous input abstains rather than silently selecting defaults.
- Keep this branch independent of the Glyph replacements. Preserve current bank and manual workflows.
- PDF and image extraction use the same future adapter contract; no claim of PDF/OCR/model support until implemented and validated.

## Verification
Write behavior tests before production code. Run focused domain tests and attempt Android host tests. On a physical phone check no-model/manual entry, known versus unknown merchant, currency mismatch, ambiguous voice text, CSV error rows and saved/discarded drafts, and repeated import (no duplicate ledger entry). Weights and local runtime absent by design; profile and device benchmarks before enabling models.

## Results
- 18 ingestion domain tests passed on isolated Kotlin 2.3.10/JUnit, including structured model output, exact amounts, CSV, profile isolation, uncertainty, recurring candidates and per-currency aggregates.
- Eight Quick Entry ViewModel tests passed using the real repository port/domain classes, Kotlin/JVM and AndroidX lifecycle desktop runtime (four pre-existing date tests and four new strict-review cases).
- Added Android queue / import tests but could not execute Robolectric or build the APK: Gradle wrapper download failed (network unreachable) and no Android SDK or device was available. Test picker, speech recognition, rendered UI and notification flows on device before release.
- No Gemma/Qwen weights, native LiteRT engine or Jev/Kev added. No live financial data used.
