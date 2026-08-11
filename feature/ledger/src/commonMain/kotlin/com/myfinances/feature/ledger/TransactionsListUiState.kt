package com.myfinances.feature.ledger

import com.myfinances.reporting.domain.TransactionListItem

/**
 * One date-bucketed group of rows, in display order — see [dateBucketLabel] for how [label] is
 * derived and [groupIntoSections] for how a flat, newest-first [TransactionListItem] list is
 * partitioned into these.
 */
data class TransactionSection(val label: String, val items: List<TransactionListItem>)

/**
 * Screen state for the TransactionsList screen.
 *
 * [EmptyNoData] (the ledger itself has no entries) and [EmptySearch] (the query matched nothing
 * against a non-empty ledger) are kept as distinct, NAMED states rather than one ad-hoc
 * `sections.isEmpty()` branch — they demand different copy and CTA (design D5), and a boolean
 * branch is not falsifiable (`myfinances-testing`).
 *
 * [Populated] carries [Populated.query] (not just the filtered [Populated.sections]) so the
 * screen's search field can always reflect what the user actually typed, the same "screen renders
 * straight off state, never re-derives" shape [DashboardUiState] already uses.
 *
 * [Failed] carries nothing — the retry action is [TransactionsListViewModel.retry], wired at the
 * call site, mirroring [DashboardUiState.Failed].
 */
sealed interface TransactionsListUiState {
    data object Loading : TransactionsListUiState
    data object EmptyNoData : TransactionsListUiState
    data class EmptySearch(val query: String) : TransactionsListUiState
    data class Populated(val sections: List<TransactionSection>, val query: String) : TransactionsListUiState
    data object Failed : TransactionsListUiState
}
