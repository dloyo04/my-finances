package com.myfinances.feature.ledger

import com.myfinances.ledger.domain.EntryType
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption

/**
 * One row of a split-category edit — the user-typed counterpart of
 * [com.myfinances.ledger.domain.CategoryAllocation], kept as raw text so an unparseable or
 * in-progress amount can be held in the field without throwing (design "Split-allocation editing").
 */
data class AllocationDraft(
    val categoryId: String?,
    val amountText: String,
)

/**
 * The Edit Transaction form's own editable field state, one snapshot per keystroke.
 *
 * Both [categoryId] and [allocations] are carried at once rather than one replacing the other:
 * [categoryId] is the single-category picker's own selection, [allocations] is populated only
 * once the user opens the split editor. [EditTransactionViewModel] collapses the two into
 * [com.myfinances.ledger.domain.LedgerEntry]'s single-categoryId-or-split-allocations shape at
 * assembly time, so the form never has to enforce that invariant itself.
 *
 * [dateText] is the formatted display value shown in the date row (design D12) — the date picker
 * writes a new [kotlin.time.Instant] and the ViewModel reformats it into this field; there is no
 * raw-text date entry.
 *
 * Value equality against a pristine copy of itself IS the dirty check (design D6) — no separate
 * `isDirty` flag to keep in sync with every field mutator.
 */
data class TransactionEditFormState(
    val amountText: String,
    val accountId: String,
    val categoryId: String?,
    val allocations: List<AllocationDraft> = emptyList(),
    val payee: String,
    val note: String,
    val dateText: String,
    val tags: List<String> = emptyList(),
)

/**
 * Why a save attempt did not reach [EditTransactionUiState.Saved].
 *
 * Every non-`Updated` arm of both [com.myfinances.ledger.usecase.EditTransactionUseCase.Result]
 * and [com.myfinances.ledger.usecase.EditTransferResult] maps to exactly one of these — the
 * screen reads a domain-specific reason instead of a generic failure flag. [FormInvalid] is the
 * net for the one case neither use case reports: [com.myfinances.ledger.domain.LedgerEntry]'s own
 * `init {}` throwing on an assembled entry that [TransactionEditValidation] did not catch.
 */
sealed interface SaveError {
    data object CannotEditReconciliationAdjustment : SaveError
    data object EntryNotFound : SaveError
    data object CannotChangeEntryType : SaveError
    data object CannotEditArchivedEntry : SaveError
    data object NotATransfer : SaveError
    data object InvalidAmount : SaveError
    data object MissingConversionInfo : SaveError
    data object FormInvalid : SaveError
}

/**
 * Screen state for the Edit Transaction form (design "ViewModel state machine").
 *
 * Unlike [TransactionDetailUiState], there is a fourth state: [Saved] is a terminal state, not a
 * one-shot event — design D11 found zero `SharedFlow` usages anywhere in any `core` or `feature`
 * module's commonMain, so this screen follows the same StateFlow-only precedent every other
 * ViewModel in this module already does.
 */
sealed interface EditTransactionUiState {
    data object Loading : EditTransactionUiState

    data class Editing(
        val original: TransactionEditFormState,
        val form: TransactionEditFormState,
        val entryType: EntryType,
        val accounts: List<AccountOption>,
        val categories: List<CategoryOption>,
        val validation: TransactionEditValidation,
        val isSaving: Boolean = false,
        val saveError: SaveError? = null,
        val showDiscardConfirm: Boolean = false,
    ) : EditTransactionUiState {
        /** design D6: dirty tracking is value equality against the pristine [original], not a flag. */
        val isDirty: Boolean get() = form != original
    }

    data object Failed : EditTransactionUiState
    data object Saved : EditTransactionUiState
}
