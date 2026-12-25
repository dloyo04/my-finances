# NoMoney Glyph / Retro Hardware

Replaces the seven volumetric animations with eleven monochrome 25 × 25 illustrations. The original deck is superseded by this artwork; NoMoney uses the same renderer for the Glyph Toy, app-level feedback and the Settings previews.

![NoMoney Retro Hardware catalogue and use cases](layout.png)

| Design | Native visual state | When it starts | When it ends |
|---|---|---|---|
| MINT | `IDLE` | Toy is idle, no higher priority signal; coin rotates around its vertical axis | Recording, temporary signal, or active alert |
| REC | `VOICE_RECORDING` | Recognition is ready during Glyph button hold; cassette reels roll and real RMS drives its level LEDs | Release, final recognition or cancellation |
| PRINT | `VOICE_PROCESSING` | Recording released and awaiting/handling transcription results | Result succeeds, fails or times out |
| CLIP | `VOICE_DRAFT_READY` | The voice parser produced an accepted pending draft | Brief feedback, then HOLD if still pending |
| VAULT | `TRANSACTION_SAVED` | Successful ledger write via Quick Entry or its widget | Brief feedback then return to pending alerts |
| JAM | `VOICE_ERROR` | Recording unavailable, transcript/parser failure, or draft rejected | Brief feedback then return to idle/alerts |
| TERMINAL | `NOTIF_BANK` | A newly detected bank draft is accepted by the existing store | Brief feedback then HOLD |
| HOLD | `PAYMENT_PENDING` | At least one persisted bank/voice draft awaits a decision, regardless of shade notification visibility | Last draft is saved or explicitly discarded |
| METER | `NOTIF_BUDGET` | Existing budget notification is active; the needle reflects the percentage carried by the alert | Notification opened/dismissed |
| TROPHY | `NOTIF_GOAL` | Existing savings goal reached notification | Notification opened/dismissed |
| ALARM | `NOTIF_DUE` | Existing installment/recurring payment due notification | Notification opened/dismissed |

No payment amount, account name or other sensitive data appears on the Matrix. An active draft never means it was recorded. Swiping an Android shade notification does **not** discard its underlying draft. AOD is a fixed dim representation of the selected real alert (or MINT); transient feedback is not shown in AOD. Alert priority and cycling are preserved.

Settings offers all eleven previews. METER's Settings preview uses a demonstration value (75% in the adapter); a live alert uses its own percentage, or an empty dial if an older notification has no numeric payload. REC preview simulates a level only in Settings; live recording supplies RMS. The parser and ledger are unchanged; this PR does not add the local AI model.

## Assets and renderer

- `frames/*.json`: eleven editable designs in [Glyph Museum format v1](https://glyphmuseum.com/developers) (489 integer intensities 0–255 in row-major order, duration ms per frame). `meter-face.json` is an additional static dial face; a real needle is composited at runtime.
- `layout.png`: design documentation / catalogue approved for this PR's direction.
- `tools/generate_retro_glyph_frames.py`: deterministic standard-library compiler for the checked-in JSONs. Run from the repository root with Python 3; regenerate `RetroGlyphFrames.kt` instead of hand-editing its compressed atlas.
- `GlyphMatrixShaderRenderer`: pure Kotlin frame selection, exact active-LED row expansion, 8-bit to 12-bit PWM conversion, live RMS/needle overlays, and dim static AOD. The class name is retained for callers; no previous SDF shader remains.
- Native [Nothing Glyph Matrix SDK](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit) accepts a 625-element square; use the exact active row pattern, not the packed 489 values directly.

Artwork is monochrome on hardware; Signal Red is used only as a document accent.

## Verification and device acceptance

- Unit tests: all 11 states have valid 625-cell outputs, deterministic looping, exact 489 active positions, MINT's visible rotation, RMS behavior, actual budget percentage, and static/dim AOD.
- Tracker regression: HOLD persists after shade notifications clear and stops only when the final stored draft is removed.
- Manual on Phone (3): preview all designs; test a real voice draft, a failed dictation, a bank draft, opening/swiping notification without resolving the draft, explicitly discarding, successful save, several concurrent alerts, budget percentage changes, lock screen/AOD, and ending a Toy session. Verify a successful save produces VAULT only after persistence, not when a draft is created.
- Full project build and Android/device tests are still required before release. No change to application version or APK in this PR.
