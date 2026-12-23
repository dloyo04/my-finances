package com.nomoney.ui.form

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@Composable
actual fun rememberDatePickerLauncher(
    selectedDate: LocalDate?,
    onDateSelect: (LocalDate) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    return remember(context, selectedDate, onDateSelect) {
        {
            val initial = selectedDate ?: Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            DatePickerDialog(
                context,
                { _, year, month, day -> onDateSelect(LocalDate(year, month + 1, day)) },
                initial.year,
                initial.monthNumber - 1,
                initial.dayOfMonth,
            ).show()
        }
    }
}
