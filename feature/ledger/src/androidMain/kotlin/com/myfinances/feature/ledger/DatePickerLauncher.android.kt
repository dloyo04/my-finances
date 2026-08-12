package com.myfinances.feature.ledger

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * `android.app.DatePickerDialog` seeded with today's date: [TransactionEditFormState.dateText] is
 * a formatted display string only, so the raw [Instant] the entry currently holds is not available
 * to pre-select from. An untouched date is unaffected either way, since nothing writes back unless
 * the user actively picks a new one.
 */
@Composable
actual fun rememberDatePickerLauncher(onDateSelect: (Instant) -> Unit): () -> Unit {
    val context = LocalContext.current
    return remember(context, onDateSelect) {
        {
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val picked = LocalDate(year, month + 1, dayOfMonth)
                    onDateSelect(picked.atStartOfDayIn(TimeZone.currentSystemDefault()))
                },
                today.year,
                today.monthNumber - 1,
                today.dayOfMonth,
            ).show()
        }
    }
}
