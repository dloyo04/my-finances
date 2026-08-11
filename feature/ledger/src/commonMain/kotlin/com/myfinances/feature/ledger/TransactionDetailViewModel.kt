package com.myfinances.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.reporting.domain.TransactionDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Fetches one entry's detail by id. A function type rather than
 * [com.myfinances.reporting.usecase.GetTransactionDetailUseCase] itself — same seam shape as
 * [LoadTransactionsList]: the ViewModel needs "something that answers one [TransactionDetail]? for
 * an id", not the use case's three repository collaborators.
 */
typealias LoadTransactionDetail = suspend (String) -> TransactionDetail?

/**
 * State holder for the Transaction Detail screen (design "ViewModel state machine").
 *
 * [entryId] is fixed for this ViewModel's lifetime — restored from the route argument alone
 * (design "Navigation contract"), never from retained instance state — and [load] re-derives
 * [state] from it on both `init` and [retry].
 *
 * `null` from [loadTransactionDetail] (no such entry) and a thrown [Throwable] both reach
 * [TransactionDetailUiState.Failed] — the spec's single "not found or errored" outcome, distinct
 * from an archived entry, which still reaches [TransactionDetailUiState.Populated] with
 * [TransactionDetail.archivedAt] set. A thrown [CancellationException] is rethrown rather than
 * turned into [TransactionDetailUiState.Failed] — same rule [TransactionsListViewModel] already
 * follows.
 */
class TransactionDetailViewModel(
    private val entryId: String,
    private val loadTransactionDetail: LoadTransactionDetail,
) : ViewModel() {

    private val _state = MutableStateFlow<TransactionDetailUiState>(TransactionDetailUiState.Loading)
    val state: StateFlow<TransactionDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        _state.value = TransactionDetailUiState.Loading
        viewModelScope.launch {
            try {
                val detail = loadTransactionDetail(entryId)
                _state.value = if (detail != null) {
                    TransactionDetailUiState.Populated(detail)
                } else {
                    TransactionDetailUiState.Failed
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = TransactionDetailUiState.Failed
            }
        }
    }
}
