package com.myfinances.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.reporting.domain.TransactionListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Fetches the whole transactions list, one shot. A function type rather than
 * [com.myfinances.reporting.usecase.GetTransactionsListUseCase] itself — same seam shape as
 * [LoadDashboardHome]: the ViewModel needs "something that answers a list of
 * [TransactionListItem]s", not the use case's three repository collaborators.
 */
typealias LoadTransactionsList = suspend () -> List<TransactionListItem>

/**
 * State holder for the TransactionsList screen.
 *
 * Loads the full list once on construction and caches it in [cachedItems]; [onQueryChange]
 * re-filters and re-groups that cache in-memory — it MUST NOT trigger a new [loadTransactionsList]
 * call (R6). Search matches [TransactionListItem.payee] and [TransactionListItem.note],
 * case-insensitively (spec R6/design "Resolved" note); grouping runs through
 * [groupIntoSections]/[dateBucketLabel] (design D4), so [TransactionsListScreen] (a later slice)
 * stays a pure function of [state].
 *
 * [cachedItems] is nullable rather than defaulting to an empty list so a query typed before the
 * first [load] resolves is remembered (in [query]) without prematurely producing
 * [TransactionsListUiState.EmptyNoData] out of an empty placeholder cache.
 *
 * A thrown [CancellationException] is rethrown rather than turned into
 * [TransactionsListUiState.Failed] — same rule [DashboardViewModel] already follows.
 */
class TransactionsListViewModel(
    private val loadTransactionsList: LoadTransactionsList,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val _state = MutableStateFlow<TransactionsListUiState>(TransactionsListUiState.Loading)
    val state: StateFlow<TransactionsListUiState> = _state.asStateFlow()

    private var cachedItems: List<TransactionListItem>? = null
    private var query: String = ""

    init {
        load()
    }

    fun retry() {
        load()
    }

    /** Re-filters the cached list — never re-fetches (R6). No-op while [cachedItems] is still null. */
    fun onQueryChange(query: String) {
        this.query = query
        val items = cachedItems ?: return
        _state.value = buildState(items, query)
    }

    private fun load() {
        _state.value = TransactionsListUiState.Loading
        viewModelScope.launch {
            try {
                val items = loadTransactionsList()
                cachedItems = items
                _state.value = buildState(items, query)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = TransactionsListUiState.Failed
            }
        }
    }

    private fun buildState(items: List<TransactionListItem>, query: String): TransactionsListUiState {
        // A genuinely empty ledger always wins over a typed query — clearing the search box
        // must land back here, not on a phantom "Populated" with zero sections (design D5).
        if (items.isEmpty()) return TransactionsListUiState.EmptyNoData

        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            items
        } else {
            items.filter { item ->
                item.payee?.contains(trimmedQuery, ignoreCase = true) == true ||
                    item.note?.contains(trimmedQuery, ignoreCase = true) == true
            }
        }

        if (filtered.isEmpty()) return TransactionsListUiState.EmptySearch(query)

        val sections = groupIntoSections(filtered, timeZone, today())
        return TransactionsListUiState.Populated(sections = sections, query = query)
    }
}
