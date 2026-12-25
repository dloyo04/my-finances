package com.nomoney.ui.form

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

/** Opens the platform calendar and reports only a confirmed local date. */
@Composable
expect fun rememberDatePickerLauncher(
    selectedDate: LocalDate?,
    onDateSelect: (LocalDate) -> Unit,
): () -> Unit
