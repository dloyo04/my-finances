package com.nomoney.feature.goals

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

/** Opens the platform calendar without converting a goal's date into an instant. */
@Composable
internal expect fun rememberGoalDatePickerLauncher(
    selectedDate: LocalDate?,
    onDateSelect: (LocalDate) -> Unit,
): () -> Unit
