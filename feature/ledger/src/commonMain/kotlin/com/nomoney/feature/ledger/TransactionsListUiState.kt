package com.nomoney.feature.ledger

import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.reporting.domain.TransactionListItem

/**
 * One date-bucketed group of rows, in display order — see [dateBucketLabel] for how [label] is
 * derived and [groupIntoSections] for how a flat, newest-first [TransactionListItem] list is
 * partitioned into these.
 */
data class TransactionSection(val label: String, val items: List<TransactionListItem>)

/**
 * Screen state for the TransactionsList screen.
 */
sealed interface TransactionsListUiState {
    data object Loading : TransactionsListUiState
    data object EmptyNoData : TransactionsListUiState
    data class EmptySearch(
        val query: String,
        val debtFilter: DebtFilter = DebtFilter.ALL,
        val selectedTag: String? = null,
        val availableTags: List<String> = emptyList(),
    ) : TransactionsListUiState
    data class Populated(
        val sections: List<TransactionSection>,
        val query: String,
        val debtFilter: DebtFilter = DebtFilter.ALL,
        val selectedTag: String? = null,
        val availableTags: List<String> = emptyList(),
    ) : TransactionsListUiState
    data object Failed : TransactionsListUiState
}
