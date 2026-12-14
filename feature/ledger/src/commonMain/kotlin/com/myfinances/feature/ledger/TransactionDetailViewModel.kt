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
typealias ToggleDebtSettled = suspend (String) -> Unit
typealias ArchiveTransaction = suspend (String) -> Unit

class TransactionDetailViewModel(
    private val entryId: String,
    private val loadTransactionDetail: LoadTransactionDetail,
    private val toggleDebtSettled: ToggleDebtSettled = {},
    private val archiveTransaction: ArchiveTransaction = {},
) : ViewModel() {

    private val _state = MutableStateFlow<TransactionDetailUiState>(TransactionDetailUiState.Loading)
    val state: StateFlow<TransactionDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    fun onToggleDebtSettled() {
        viewModelScope.launch {
            runCatching { toggleDebtSettled(entryId) }
            load()
        }
    }

    fun onDelete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            runCatching { archiveTransaction(entryId) }
                .onSuccess { onDeleted() }
        }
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
