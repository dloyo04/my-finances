package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.TimeZone
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feature's entry point for the add-entry form: the container half of the container and
 * presentational split, with [AddEntryScreen] as the presentational half, the same shape
 * [EditTransactionRoute] uses.
 *
 * [onSaved] fires once the view model reaches [AddEntryUiState.Saved], a terminal state rather
 * than a one-shot event, so the route reacts to it from a [LaunchedEffect] and a recomposition can
 * never replay it. [onClose] is the close icon: nothing has to be confirmed, because the form holds
 * no entry until the user saves.
 *
 * [timeZone] is the zone the form words its date in; it is a parameter only so a test can pin it.
 */
@Composable
fun AddEntryRoute(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    viewModel: AddEntryViewModel = koinViewModel { parametersOf(AddEntryMode.Create) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is AddEntryUiState.Saved) onSaved()
    }

    AddEntryScreen(
        state = state,
        onClose = onClose,
        onTypeSelect = viewModel::updateType,
        onKey = viewModel::onKey,
        onAccountSelect = viewModel::updateAccount,
        onCategorySelect = viewModel::updateCategory,
        onSourceSelect = viewModel::updateSource,
        onPayeeChange = viewModel::updatePayee,
        onNoteChange = viewModel::updateNote,
        onDateSelect = viewModel::updateDate,
        onSave = viewModel::save,
        onSaveAndAddAnother = viewModel::saveAndAddAnother,
        onRetry = viewModel::retry,
        modifier = modifier,
        timeZone = timeZone,
    )
}
