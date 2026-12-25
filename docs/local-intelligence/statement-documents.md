# Import statements from PDF or screenshots

Open **Por confirmar → Importar estado de cuenta**. CSV retains the original portable signed-amount format. For a PDF or capture, first select the actual account and confirm its currency; then choose the document with Android's file picker. The preview reports recognized movements and invalid rows. A batch with ambiguous rows cannot be staged. Correct/crop the source or export CSV instead. Every staged movement still needs individual review and category selection; importing never writes ledger entries.

## Supported visual layouts

- Dated movement lines with an explicit +/− sign or debit/credit label (Spanish or English), e.g. `17/12/2026 Café REF:1234 -12,50 VES`, `2026-12-18 Nomina crédito 100.00 USD`.
- Separate aligned columns with recognizable single-word date, description, debit, credit and optional reference/balance headers. An explicit zero or blank opposite column is permitted; two nonzero columns are rejected. Running balances are not income or expenses. Each page needs its own recognizable header.
- ISO dates and day-first dates with four-digit years. The user is told the convention in the UI before selecting the file. US month-first and dates without years require conversion to ISO/CSV.
- Exact decimal values with clear decimal punctuation, including `1.234,56` and `1,234.56`. Ambiguous three-digit separators are rejected, as are unsigned amounts lacking column/label evidence. The currency must agree with the confirmed account where explicit.
- References only when explicitly labeled or present under a reference header. Repeated references inside a document block staging rather than silently discarding either row. Matching reference IDs deduplicate against prior imports to the same account/profile. Without references, file SHA-256 plus recognized row position prevents repeats of the same extraction. Changed scans or overlapping statements without references cannot be deduplicated with certainty.

This is a conservative generic extractor, not a bank-specific layout guarantee or a verified reconciliation engine. OCR can miss a row, misread a digit or swap dates even when a candidate passes parser validation. Compare the count and every amount with the original before saving and reconcile the opening/closing balances yourself. Unrecognized or complicated statement layouts require CSV or a dedicated adapter. A generic payment receipt without a supported dated movement row, sign/label and amount is not treated as a bank statement. Transfers/refunds still need explicit manual interpretation. JPEG, PNG and WebP are supported; on Android 26–27 use upright pictures.

## Local execution and privacy

Pending rows and the IDs of removed statement rows are stored together in an Android Keystore-protected envelope. Reimporting the same file does not restore dismissed rows. Clearing the entire draft store also clears this local dismissal history. Existing readable drafts are protected on first access. A missing key or unreadable payload prevents writes rather than replacing the queue with an empty list.

The PDF reader renders one page at a time with Android `PdfRenderer`; it supports scanned, digitally generated and mixed-content PDF pages without relying on an incomplete text layer. The same bundled **ML Kit Text Recognition v2 Latin model** extracts text coordinates from each page or image. No Gemma/Qwen runtime or model download is needed for OCR. The SDK's documentation estimates about 4 MB per script per CPU architecture; actual APK size remains to be measured.

Inputs, recognized text and transaction amounts are processed on-device. ML Kit may report SDK usage/performance metrics; consult its [Terms & Privacy](https://developers.google.com/ml-kit/terms) when describing privacy/data safety. No remote financial inference is used. The selected source file is not altered or retained as an attachment. For seekable rendering, Android opens a private temporary descriptor and unlinks it before writing financial bytes; the descriptor is closed upon completion. OCR bitmaps and recognizers are released after the recognition task ends, including when the caller stops waiting.

Limits: 20 MB per document, 20 PDF pages, 2,500 px raster longest edge, 30,000 recognized fragments, 1 million text characters, 500 movements/errors, 60 seconds per OCR task. The existing CSV 1 MB and 500-row limits and 500-item pending queue remain in force.

## Verification

- 13 pure geometry/parser tests use synthetic Spanish and English examples, debit/credit plus separate balance columns, exact decimals, ambiguous fields, repeated rows, summaries, explicit currencies, references, missing dates and empty scans.
- 5 Android-independent draft mapping tests verify account/profile binding, replay IDs, source/date/amount and cross-format reference deduplication.
- The Android reader was compiled against SDK 37 and the real ML Kit API classes; the 18 parser/draft tests passed on JVM. Two added instrumentation tests render synthetic PDF/PNG and call the real bundled engine; these require a device, as does the full Compose/APK verification.
- On physical Android: test in airplane mode with a clean install; open a fictional digital PDF and scanned PDF, upright JPG/PNG screenshot, and oversized/protected PDF. Compare every recognized transaction against the synthetic fixture and verify no ledger changes until review. Confirm a canceled import leaves no file, and repeated import cannot duplicate confirmed ledger entries. Verify privacy-hidden preview. Test a low-memory phone and rotated photos before release.
- [ML Kit bundled Android OCR](https://developers.google.com/ml-kit/vision/text-recognition/v2/android), [Android PDF renderer](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer.Page), [Android ImageDecoder](https://developer.android.com/reference/android/graphics/ImageDecoder).
