package com.nomoney.feature.goals

import androidx.compose.runtime.Composable
import com.nomoney.ui.form.rememberDatePickerLauncher
import kotlinx.datetime.LocalDate

@Composable
internal actual fun rememberGoalDatePickerLauncher(
    selectedDate: LocalDate?,
    onDateSelect: (LocalDate) -> Unit,
): () -> Unit = rememberDatePickerLauncher(selectedDate, onDateSelect)
