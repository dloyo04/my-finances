package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feature's entry point for the Edit Transaction form: the container half of the container/
 * presentational split, with [EditTransactionScreen] as the presentational half — the same shape
 * [TransactionDetailRoute] already uses.
 *
 * [entryId] is resolved by the caller the same way [TransactionDetailRoute] documents; this module
 * gains no navigation dependency from it.
 *
 * The close icon's dirty-vs-clean branch lives HERE, not in [EditTransactionScreen]: only this
 * container can read [EditTransactionUiState.Editing.isDirty] against the live [viewModel], so it
 * decides whether a tap should pop immediately or ask [EditTransactionViewModel.requestDiscardConfirm]
 * to show the confirm dialog first.
 *
 * [onSaved] fires once [EditTransactionViewModel.state] reaches [EditTransactionUiState.Saved]
 * (design D11 — a terminal state, not a one-shot event) via [LaunchedEffect] rather than a direct
 * call inside `save()`, since only a composable can react to a `StateFlow` value without polling.
 */
@Composable
fun EditTransactionRoute(
    entryId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditTransactionViewModel = koinViewModel { parametersOf(entryId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is EditTransactionUiState.Saved) onSaved()
    }

    EditTransactionScreen(
        state = state,
        onAmountChange = viewModel::updateAmountText,
        onAccountSelect = viewModel::updateAccountId,
        onCategorySelect = viewModel::updateCategoryId,
        onAllocationsChange = viewModel::updateAllocations,
        onPayeeChange = viewModel::updatePayee,
        onNoteChange = viewModel::updateNote,
        onDateSelect = viewModel::updateDate,
        onSave = viewModel::save,
        onCloseAttempt = {
            val current = state
            if (current is EditTransactionUiState.Editing && current.isDirty) {
                viewModel.requestDiscardConfirm()
            } else {
                onBack()
            }
        },
        onConfirmDiscard = onBack,
        onDismissDiscard = viewModel::dismissDiscardConfirm,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}
