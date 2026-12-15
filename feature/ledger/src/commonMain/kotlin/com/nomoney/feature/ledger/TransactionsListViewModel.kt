package com.nomoney.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.reporting.domain.TransactionListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

typealias LoadTransactionsList = suspend () -> List<TransactionListItem>

class TransactionsListViewModel(
    private val loadTransactionsList: LoadTransactionsList,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val _state = MutableStateFlow<TransactionsListUiState>(TransactionsListUiState.Loading)
    val state: StateFlow<TransactionsListUiState> = _state.asStateFlow()

    private var cachedItems: List<TransactionListItem>? = null
    private var query: String = ""
    private var debtFilter: DebtFilter = DebtFilter.ALL
    private var selectedTag: String? = null

    init {
        load()
    }

    fun retry() {
        load(showLoading = true)
    }

    /** Silently reloads from the repository so deletions, edits, or widget entries reflect immediately. */
    fun refresh() {
        load(showLoading = false)
    }

    /** Re-filters the cached list — never re-fetches (R6). No-op while [cachedItems] is still null. */
    fun onQueryChange(query: String) {
        this.query = query
        val items = cachedItems ?: return
        _state.value = buildState(items)
    }

    fun onDebtFilterChange(filter: DebtFilter) {
        this.debtFilter = filter
        val items = cachedItems ?: return
        _state.value = buildState(items)
    }

    fun onTagSelected(tag: String?) {
        this.selectedTag = if (this.selectedTag == tag) null else tag
        val items = cachedItems ?: return
        _state.value = buildState(items)
    }

    fun clearAllFilters() {
        this.query = ""
        this.debtFilter = DebtFilter.ALL
        this.selectedTag = null
        val items = cachedItems ?: return
        _state.value = buildState(items)
    }

    private fun load(showLoading: Boolean = true) {
        if (showLoading) _state.value = TransactionsListUiState.Loading
        viewModelScope.launch {
            try {
                val items = loadTransactionsList()
                cachedItems = items
                _state.value = buildState(items)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = TransactionsListUiState.Failed
            }
        }
    }

    private fun buildState(items: List<TransactionListItem>): TransactionsListUiState {
        if (items.isEmpty()) return TransactionsListUiState.EmptyNoData

        val availableTags = items.flatMap { it.tags }.distinct().sorted()
        val trimmedQuery = query.trim()

        val filtered = items.filter { item ->
            val matchesDebt = when (debtFilter) {
                DebtFilter.ALL -> true
                DebtFilter.EXCLUDE_DEBT -> item.debtInfo == null
                DebtFilter.ONLY_DEBT -> item.debtInfo != null
            }
            val matchesTag = selectedTag == null || selectedTag in item.tags
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.payee?.contains(trimmedQuery, ignoreCase = true) == true ||
                item.note?.contains(trimmedQuery, ignoreCase = true) == true ||
                item.debtInfo?.counterpartyName?.contains(trimmedQuery, ignoreCase = true) == true ||
                item.tags.any { it.contains(trimmedQuery, ignoreCase = true) }

            matchesDebt && matchesTag && matchesQuery
        }

        if (filtered.isEmpty()) {
            return TransactionsListUiState.EmptySearch(
                query = query,
                debtFilter = debtFilter,
                selectedTag = selectedTag,
                availableTags = availableTags,
            )
        }

        val sections = groupIntoSections(filtered, timeZone, today())
        return TransactionsListUiState.Populated(
            sections = sections,
            query = query,
            debtFilter = debtFilter,
            selectedTag = selectedTag,
            availableTags = availableTags,
        )
    }
}
