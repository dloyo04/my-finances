package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import kotlin.time.Instant

/**
 * Returns a launcher that opens the platform date picker, seeded at today's date, and reports the
 * chosen value through [onDateSelect] — design D12's own resolution ("android.app.DatePickerDialog
 * ... via LocalContext.current", a platform framework class, not Compose Material).
 *
 * `expect`/`actual` rather than a direct `android.app.DatePickerDialog` call in this file: this
 * module's `commonMain` compiles for every declared target (today only Android, per
 * `build.gradle.kts`'s own note that iOS targets are expected the moment `:shared:reporting` gains
 * them), so the platform call itself belongs in `androidMain`, not here, regardless of how many
 * targets exist today.
 */
@Composable
expect fun rememberDatePickerLauncher(onDateSelect: (Instant) -> Unit): () -> Unit
