# Local financial intelligence

## What is included

The application bundles Android inference and OCR runtimes, not model weights. No remote financial inference is used. The basic path works without downloading a language model. A separate `:shared:ingestion` capability owns read-only interpretation and classification, independently of the ledger and Compose.

| Feature | Behavior |
|---|---|
| Manual entry | Exact matches against confirmed notes/merchant history suggest up to three active categories, scoped to the current profile and movement kind. Suggestions never select a category or save a movement. |
| Voice | The Nothing Glyph capture uses Android's on-device recognizer on supported devices (API 31+). Only final transcripts are accepted; the conservative Spanish parser abstains on conflicting/ambiguous amounts, missing currencies, negation, transfers and dates it cannot handle. A valid draft enters Por confirmar. Unsupported recognition does not fall back to an online recognizer. |
| Statement | Por confirmar > Importar estado de cuenta. Choose UTF-8 CSV, PDF or a screenshot. Select the account and currency, inspect the count, preview and errors, then add drafts. Each row is confirmed individually through Quick Entry. No ledger changes at import time. |
| Financial insights | Pure exact-decimal monthly totals by currency/profile and possible recurring expense detection. These facts can be presented or explained later; there is no new insight dashboard in this branch. |
| Local model integration | `LocalFinancialModel`, `StructuredTextRuntime` and `JsonFinancialModel` provide the shared typed extraction and category ranking contracts for Qwen 3.5 0.8B and Gemma 4 E2B. In Ajustes → Inteligencia local, opt into Qwen or Gemma by downloading/importing verified model files and activating one. Android voice and Quick Entry use the same LiteRT-LM adapter. Model output cannot change unambiguous voice evidence; a failed inference falls back to conservative rules. |

## Data safety
A strict review uses the saved draft from the store, not notification extras. Imported or voice drafts neither default to the first account/category nor silently convert currency. They stay scoped to their originating profile; account/category are checked again before recording. The ledger uses a stable per-draft ID through the existing transaction use case. Reopening an already saved draft will not create a second posting. Bank notifications keep their existing legacy flow.

The file import parser requires explicit signed decimal amounts and ISO dates. A row's sign determines income or expense; transfer matching, refunds and reconciliation require future explicit domain decisions. The preview is a staging queue, not an atomic ledger batch. References are scoped to the selected account/profile, and without a reference the exact-file fingerprint + row identity is used. Identical rows without references are preserved. Re-exported overlapping files without references require manual review; no heuristic dedup silently removes transactions. CSV limit: 1 MB per file. Visual imports use bundled Latin OCR, with bounded PDF/image extraction and conservative layout detection. The queue supports 500 review drafts and is paginated; no silently truncated batches. See [visual imports](statement-documents.md) for the supported layouts, limits and OCR accuracy caveats.

### CSV example

```csv
date,description,amount,currency,reference
2026-12-01,"Café, Avila",-12.50,USD,example-1
2026-12-02,Nomina,40.00,USD,example-2
```

Reference is optional. Currency must match the chosen account. Correct invalid rows before staging. Select a category before saving; a selected account from the import is locked to that account for review.

## Local models and visual import

- [Installing, activating and testing Qwen 3.5 and Gemma 4](models.md): actual CPU runtime, opt-in model packs pinned by revision and SHA-256, storage and memory guard, synthetic expense self-test and no write access.
- [PDF and screenshot import](statement-documents.md): bundled ML Kit Latin recognition with native PDF rendering, conservative signed/column extraction, individual review and duplicate protection.
- Model weights stay outside the APK and backups; Basic mode remains available. A device may meet nominal specifications but still fail to run a model. The synthetic probe checks a real model without creating a transaction.
- Jev/Kev are deferred. Financial insights remain read-only domain functions; no automatic subscriptions or analytics dashboard are added by this change.

## Verification

Run `./gradlew :shared:ingestion:testAndroidHostTest :feature:quickentry:testAndroidHostTest :androidApp:testDebugUnitTest`. The isolated JVM domain and ViewModel tests are additional checks, not a complete Android APK build. Physical-device verification is required for the SAF picker, Compose screens, notification lifecycle, OCR, on-device speech recognizer and actual model weights. See [release verification](verification.md).
