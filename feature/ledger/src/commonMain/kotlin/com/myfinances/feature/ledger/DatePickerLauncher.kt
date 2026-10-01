package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Returns a launcher that opens the platform date picker and reports the chosen value through
 * [onDateSelect]. On Android that is the framework `android.app.DatePickerDialog`, opened from
 * `LocalContext.current`, because the project does not use Compose Material.
 *
 * [initialDate] is the day the picker opens on, today when `null`. [maxDate] is the last day it
 * lets the user choose; `null` leaves it unbounded. Both default to "no opinion" so a caller that
 * predates them keeps its behaviour, and [onDateSelect] comes first for the same reason: the
 * existing positional call keeps compiling.
 *
 * `expect`/`actual` rather than a direct `android.app.DatePickerDialog` call in this file: this
 * module's `commonMain` compiles for every declared target (today only Android, per
 * `build.gradle.kts`'s own note that iOS targets are expected the moment `:shared:reporting` gains
 * them), so the platform call itself belongs in `androidMain`, not here, regardless of how many
 * targets exist today.
 */
@Composable
expect fun rememberDatePickerLauncher(
    onDateSelect: (Instant) -> Unit,
    initialDate: LocalDate? = null,
    maxDate: LocalDate? = null,
): () -> Unit
