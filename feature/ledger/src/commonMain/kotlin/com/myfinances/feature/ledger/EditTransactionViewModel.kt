package com.myfinances.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.usecase.EditTransactionUseCase
import com.myfinances.ledger.usecase.EditTransferRequest
import com.myfinances.ledger.usecase.EditTransferResult
import com.myfinances.money.AmountInput
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.TransactionEditForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Instant

/** Fetches the raw entry and picker option lists an edit needs. A function type rather than
 * [com.myfinances.reporting.usecase.GetTransactionEditFormUseCase] itself — same seam shape as
 * [LoadTransactionDetail]. */
typealias LoadTransactionEditForm = suspend (String) -> TransactionEditForm?

/** Persists an edited INCOME/EXPENSE/ADJUSTMENT entry. */
typealias SaveTransactionEdit = suspend (LedgerEntry) -> EditTransactionUseCase.Result

/** Persists an edited TRANSFER entry. */
typealias SaveTransferEdit = suspend (EditTransferRequest) -> EditTransferResult

/**
 * State holder for the Edit Transaction form (design "ViewModel state machine").
 *
 * [entryId] is fixed for this ViewModel's lifetime — restored from the route argument alone, same
 * as [TransactionDetailViewModel] — and [load] re-derives [state] from it on both `init` and
 * [retry]. A `null` load result and a thrown [Throwable] both reach [EditTransactionUiState.Failed];
 * a thrown [CancellationException] is rethrown rather than turned into a state, matching
 * [TransactionDetailViewModel]'s own rule.
 *
 * Saving branches on the loaded entry's [EntryType] (design D2): TRANSFER routes through
 * [saveTransferEdit], everything else (INCOME/EXPENSE, and defensively ADJUSTMENT, which the edit
 * pencil never surfaces in the first place) routes through [saveTransactionEdit] — which itself
 * still rejects an ADJUSTMENT edit as [SaveError.CannotEditReconciliationAdjustment].
 */
class EditTransactionViewModel(
    private val entryId: String,
    private val loadTransactionEditForm: LoadTransactionEditForm,
    private val saveTransactionEdit: SaveTransactionEdit,
    private val saveTransferEdit: SaveTransferEdit,
) : ViewModel() {

    private val _state = MutableStateFlow<EditTransactionUiState>(EditTransactionUiState.Loading)
    val state: StateFlow<EditTransactionUiState> = _state.asStateFlow()

    // The raw entry backing the current Editing state, and the currency every amount/allocation
    // in the form is denominated in — kept alongside `_state` rather than re-derived from it,
    // since neither survives a value-equality-based `TransactionEditFormState` round trip.
    private var loadedEntry: LedgerEntry? = null
    private var currency: CurrencyCode? = null
    private var occurredAt: Instant? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        _state.value = EditTransactionUiState.Loading
        viewModelScope.launch {
            try {
                val form = loadTransactionEditForm(entryId)
                if (form == null) {
                    _state.value = EditTransactionUiState.Failed
                    return@launch
                }
                val entry = form.entry
                val entryCurrency = entry.editSourcePosting().currency
                loadedEntry = entry
                currency = entryCurrency
                occurredAt = entry.occurredAt

                val formState = entry.toFormState()
                _state.value = EditTransactionUiState.Editing(
                    original = formState,
                    form = formState,
                    entryType = entry.entryType,
                    accounts = form.accounts,
                    categories = form.categories,
                    validation = TransactionEditValidation.of(formState, entry.entryType, entryCurrency),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = EditTransactionUiState.Failed
            }
        }
    }

    fun updateAmountText(value: String) = updateForm { it.copy(amountText = value) }

    fun updateAccountId(value: String) = updateForm { it.copy(accountId = value) }

    fun updateCategoryId(value: String?) = updateForm { it.copy(categoryId = value, allocations = emptyList()) }

    fun updatePayee(value: String) = updateForm { it.copy(payee = value) }

    fun updateNote(value: String) = updateForm { it.copy(note = value) }

    fun updateDate(value: Instant) {
        occurredAt = value
        updateForm { it.copy(dateText = TransactionDetailLabels.formatDate(value)) }
    }

    fun updateAllocations(value: List<AllocationDraft>) = updateForm { it.copy(categoryId = null, allocations = value) }

    fun requestDiscardConfirm() {
        val current = _state.value
        if (current is EditTransactionUiState.Editing) {
            _state.value = current.copy(showDiscardConfirm = true)
        }
    }

    fun dismissDiscardConfirm() {
        val current = _state.value
        if (current is EditTransactionUiState.Editing) {
            _state.value = current.copy(showDiscardConfirm = false)
        }
    }

    private fun updateForm(transform: (TransactionEditFormState) -> TransactionEditFormState) {
        val current = _state.value
        if (current !is EditTransactionUiState.Editing) return
        val entryCurrency = currency ?: return
        val updated = transform(current.form)
        _state.value = current.copy(
            form = updated,
            validation = TransactionEditValidation.of(updated, current.entryType, entryCurrency),
            saveError = null,
        )
    }

    fun save() {
        val current = _state.value
        if (current !is EditTransactionUiState.Editing) return
        if (!current.validation.isValid || current.isSaving) return
        val entry = loadedEntry ?: return
        val at = occurredAt ?: entry.occurredAt

        _state.value = current.copy(isSaving = true, saveError = null)
        viewModelScope.launch {
            try {
                val saveError = if (current.entryType == EntryType.TRANSFER) {
                    submitTransfer(entry, current.form, at)
                } else {
                    submitTransaction(entry, current.form, at)
                }
                _state.value = if (saveError == null) {
                    EditTransactionUiState.Saved
                } else {
                    current.copy(isSaving = false, saveError = saveError)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = current.copy(isSaving = false, saveError = SaveError.FormInvalid)
            }
        }
    }

    private suspend fun submitTransaction(existing: LedgerEntry, form: TransactionEditFormState, at: Instant): SaveError? {
        val entry = buildUpdatedEntry(existing, form, at) ?: return SaveError.FormInvalid
        return when (saveTransactionEdit(entry)) {
            EditTransactionUseCase.Result.Updated -> null
            EditTransactionUseCase.Result.CannotEditReconciliationAdjustment -> SaveError.CannotEditReconciliationAdjustment
            EditTransactionUseCase.Result.NotFound -> SaveError.EntryNotFound
            EditTransactionUseCase.Result.CannotChangeEntryType -> SaveError.CannotChangeEntryType
            EditTransactionUseCase.Result.CannotEditArchivedEntry -> SaveError.CannotEditArchivedEntry
        }
    }

    private suspend fun submitTransfer(existing: LedgerEntry, form: TransactionEditFormState, at: Instant): SaveError? {
        val request = buildTransferRequest(existing, form, at) ?: return SaveError.FormInvalid
        return when (saveTransferEdit(request)) {
            EditTransferResult.Updated -> null
            EditTransferResult.NotFound -> SaveError.EntryNotFound
            EditTransferResult.NotATransfer -> SaveError.NotATransfer
            EditTransferResult.CannotEditArchivedEntry -> SaveError.CannotEditArchivedEntry
            EditTransferResult.InvalidAmount -> SaveError.InvalidAmount
            EditTransferResult.MissingConversionInfo -> SaveError.MissingConversionInfo
        }
    }

    /**
     * Assembles the edited entry with `existing.copy(...)`, called only after
     * [TransactionEditValidation.isValid] — the try/catch net around [LedgerEntry]'s own
     * `init {}` throwing is the [SaveError.FormInvalid] arm, since validation is the primary path
     * and a form must never crash the app (design "Interfaces / Contracts").
     */
    private fun buildUpdatedEntry(existing: LedgerEntry, form: TransactionEditFormState, at: Instant): LedgerEntry? = runCatching {
        val posting = existing.editSourcePosting()
        val parsed = BigDecimal.parseString(AmountInput.toDecimalOrNull(form.amountText.trim())!!)
        val signedAmount = if (existing.entryType == EntryType.INCOME) parsed else parsed.negate()
        val updatedPosting = posting.copy(amount = signedAmount, accountId = form.accountId)

        val (categoryId, categoryAllocations) = when {
            form.allocations.size >= 2 -> null to form.allocations.map {
                CategoryAllocation(
                    categoryId = requireNotNull(it.categoryId) { "allocation must have a category" },
                    amount = Money(BigDecimal.parseString(AmountInput.toDecimalOrNull(it.amountText.trim())!!), posting.currency),
                )
            }
            form.allocations.size == 1 -> form.allocations.single().categoryId to emptyList()
            else -> form.categoryId to emptyList()
        }

        existing.copy(
            postings = listOf(updatedPosting),
            occurredAt = at,
            payee = form.payee.ifBlank { null },
            note = form.note.ifBlank { null },
            categoryId = categoryId,
            categoryAllocations = categoryAllocations,
            tags = form.tags,
        )
    }.getOrNull()

    private fun buildTransferRequest(existing: LedgerEntry, form: TransactionEditFormState, at: Instant): EditTransferRequest? = runCatching {
        val debit = existing.postings.minBy { it.amount }
        val parsed = BigDecimal.parseString(AmountInput.toDecimalOrNull(form.amountText.trim())!!)
        EditTransferRequest(
            entryId = existing.id,
            sourceAmount = Money(parsed, debit.currency),
            occurredAt = at,
            payee = form.payee.ifBlank { null },
            note = form.note.ifBlank { null },
        )
    }.getOrNull()

    /** The posting whose currency and magnitude the amount field represents: the transfer's
     * source (debit) leg, or the entry's single posting for everything else. */
    private fun LedgerEntry.editSourcePosting() =
        if (entryType == EntryType.TRANSFER) postings.minBy { it.amount } else postings.single()

    private fun LedgerEntry.toFormState(): TransactionEditFormState {
        val posting = editSourcePosting()
        return TransactionEditFormState(
            amountText = posting.amount.abs().toStringExpanded(),
            accountId = posting.accountId,
            categoryId = categoryId,
            allocations = categoryAllocations.map { AllocationDraft(it.categoryId, it.amount.amount.toStringExpanded()) },
            payee = payee.orEmpty(),
            note = note.orEmpty(),
            dateText = TransactionDetailLabels.formatDate(occurredAt),
            tags = tags,
        )
    }
}
