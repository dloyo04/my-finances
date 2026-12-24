# Local financial intelligence

## What is included

No model weights and no network inference are added to the APK. The baseline works without downloads. A separate `:shared:ingestion` capability owns read-only interpretation and classification, independently of the ledger and Compose.

| Feature | Behavior |
|---|---|
| Manual entry | Exact matches against confirmed notes/merchant history suggest up to three active categories, scoped to the current profile and movement kind. Suggestions never select a category or save a movement. |
| Voice | The Nothing Glyph capture uses Android's on-device recognizer on supported devices (API 31+). Only final transcripts are accepted; the conservative Spanish parser abstains on conflicting/ambiguous amounts, missing currencies, negation, transfers and dates it cannot handle. A valid draft enters Por confirmar. Unsupported recognition does not fall back to an online recognizer. |
| Statement | Por confirmar > Importar estado de cuenta. Choose a UTF-8 CSV, review count, preview and errors, choose its active account, then add drafts. Each row is confirmed individually through Quick Entry. No ledger changes at import time. |
| Financial insights | Pure exact-decimal monthly totals by currency/profile and possible recurring expense detection. These facts can be presented or explained later; there is no new insight dashboard in this branch. |
| Local model integration | `LocalFinancialModel`, `StructuredTextRuntime` and `JsonFinancialModel` provide the shared typed extraction and category ranking contracts for Qwen 3.5 0.8B and Gemma 4 E2B. The Android voice and Quick Entry composition roots resolve the optional model through DI; if it is absent, the offline baseline remains usable. A malformed response falls back to conservative rules. |

## Data safety
A strict review uses the saved draft from the store, not notification extras. Imported or voice drafts neither default to the first account/category nor silently convert currency. They stay scoped to their originating profile; account/category are checked again before recording. The ledger uses a stable per-draft ID through the existing transaction use case. Reopening an already saved draft will not create a second posting. Bank notifications keep their existing legacy flow.

The file import parser requires explicit signed decimal amounts and ISO dates. A row's sign determines income or expense; transfer matching, refunds and reconciliation require future explicit domain decisions. The preview is a staging queue, not an atomic ledger batch. References are scoped to the selected account/profile, and without a reference the exact-file fingerprint + row identity is used. Identical rows without references are preserved. Re-exported overlapping files without references require manual review; no heuristic dedup silently removes transactions. Limit: 1 MB per file and 500 review drafts. The queue is paginated. No PDF/OCR extractor yet.

### CSV example

```csv
date,description,amount,currency,reference
2026-12-01,"Café, Avila",-12.50,USD,example-1
2026-12-02,Nomina,40.00,USD,example-2
```

Reference is optional. Currency must match the chosen account. Correct invalid rows before staging. Select a category before saving; a selected account from the import is locked to that account for review.

## Connecting actual models

1. Keep Basic mode available for every supported phone. `ModelPolicy` only computes a conservative hardware/storage hint, not a tested device allowlist.
2. Implement a platform `StructuredTextRuntime` using an approved LiteRT-LM version and a model file in app-private storage. Constrain JSON using the supplied schema; serialize inference, bound context/output, release engine when idle/disabled. Never send transaction text to cloud or grant tools that write ledger entries.
3. Register a singleton `LocalFinancialModel` wrapping that runtime with `JsonFinancialModel`. The app uses it only if configured. Model files are explicitly downloaded/imported, checksum-verified and removable, not shipped in the APK. Qwen's mixed-quantized community port needs LiteRT-LM >=0.20; verify the exact Android artifact and Kotlin/Gradle compatibility before pinning.
4. Compare actual Qwen and Gemma extraction/classification with fictional Spanish examples, cold and warm latency, memory, disk/cache, battery and fallback. Avoid persistent loading or on-every-key model work. Use OCR/CSV/PDF deterministic amount extraction, then the model only for categorization. User confirms every change.
5. Jev/Kev and PDF/image/audio model adapters are deliberately deferred. This branch does not claim actual inference with either model or model-device compatibility.

References:
- [LiteRT-LM Kotlin API](https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md)
- [Qwen 3.5 0.8B LiteRT community builds](https://huggingface.co/litert-community/Qwen3.5-0.8B)
- [Gemma 4 E2B Android pack](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)

## Verification

Run `./gradlew :shared:ingestion:testAndroidHostTest :feature:quickentry:testAndroidHostTest :androidApp:testDebugUnitTest`. The isolated JVM domain and ViewModel tests are additional checks, not a complete Android APK build. Physical-device verification is required for the SAF picker, Compose screens, notification lifecycle and the on-device speech recognizer.
