package com.myfinances.feature.ledger

import com.myfinances.reporting.domain.TransactionDetail

/**
 * Screen state for the Transaction Detail screen — exactly one of [Loading], [Populated] or
 * [Failed] (spec "UI state machine" requirement), mirroring [TransactionsListUiState]'s own shape.
 *
 * Unlike [TransactionsListUiState], there is no `EmptyNoData`/`EmptySearch` split: this screen
 * shows exactly one record, so "not found" and "load failed" share the single [Failed] state with
 * one `retry()` action (design "ViewModel state machine" note) — retrying a genuinely absent id
 * keeps failing, which is correct and documented, not a defect.
 *
 * An archived entry is NOT a distinct state: [Populated] carries it exactly like an active one,
 * with [TransactionDetail.archivedAt] driving the screen's "Archivado" badge (spec: "an archived
 * entry additionally renders an Archived badge, never a Failed state").
 */
sealed interface TransactionDetailUiState {
    data object Loading : TransactionDetailUiState
    data class Populated(val detail: TransactionDetail) : TransactionDetailUiState
    data object Failed : TransactionDetailUiState
}
