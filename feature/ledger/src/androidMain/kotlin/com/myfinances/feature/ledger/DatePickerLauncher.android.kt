package com.myfinances.feature.ledger

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * `android.app.DatePickerDialog` opened on [initialDate], or on today when the caller has no date
 * to show. An untouched date is unaffected either way, since nothing writes back unless the user
 * actively picks a new one.
 *
 * [maxDate] is applied as the dialog's own upper bound, so the days past it are refused by the
 * picker itself rather than accepted and then rejected. The platform wants a timestamp, and the
 * last millisecond of the day is what keeps the day itself selectable.
 */
@Composable
actual fun rememberDatePickerLauncher(
    onDateSelect: (Instant) -> Unit,
    initialDate: LocalDate?,
    maxDate: LocalDate?,
): () -> Unit {
    val context = LocalContext.current
    return remember(context, onDateSelect, initialDate, maxDate) {
        {
            val zone = TimeZone.currentSystemDefault()
            val opensOn = initialDate ?: Clock.System.now().toLocalDateTime(zone).date
            val dialog = DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val picked = LocalDate(year, month + 1, dayOfMonth)
                    onDateSelect(picked.atStartOfDayIn(zone))
                },
                opensOn.year,
                opensOn.monthNumber - 1,
                opensOn.dayOfMonth,
            )
            if (maxDate != null) {
                dialog.datePicker.maxDate = maxDate.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds() - 1
            }
            dialog.show()
        }
    }
}
