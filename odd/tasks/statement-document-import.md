# Local PDF and image statement import

## Scope
- Extend the existing Por confirmar importer with a local document reader. CSV behavior remains unchanged.
- Render PDF pages sequentially and OCR documents/screenshots with the bundled Latin model. No remote inference or account access; cap input bytes, raster size and page count. No financial document is retained as an app attachment.
- The user explicitly selects the statement account/currency and confirms the extracted candidates. Recognize only dated, signed or labeled rows and unambiguous debit/credit columns; unsupported or incomplete dated lines must be surfaced. Preserve exact amounts, explicit references and file/row identity. Do not infer currency from an ambiguous symbol or confuse balance columns with transaction amounts.
- Keep extraction independent of ledger writes and model selection; reuse the current per-movement review queue, currency/profile checks and duplicate protection. Test synthetic documents only.

## Verification
Write pure parser behavior tests first. Use the actual Android build/test path if the SDK is available. Verify PDF and screenshot OCR on a physical device before release.

## Results
- Thirteen visual layout tests and five draft-identity/account binding tests pass using Kotlin 2.3.10/JUnit. The original ten visual tests all failed with the extraction removed.
- Compiled the real Android reader, draft adapter and their domain inputs against SDK 37 and the actual bundled ML Kit Text Recognition 16.0.1 dependency/API classes.
- Added two real Android instrumentation tests that create synthetic PDF and PNG input, use the actual packaged OCR, and verify recognized movement fields and PDF cache cleanup. Physical-device execution, full Compose/app compilation, and APK size measurement remain pending.
