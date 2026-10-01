package com.myfinances.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyDefinition
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.ui.keypad.KeypadKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Fetches the picker options the entry form needs. A function type rather than the reporting use
 * case itself, same seam shape as [LoadTransactionEditForm]; `null` is the answer for an entry id
 * that does not exist, which a create request (a `null` id) never gets.
 */
typealias LoadEntryForm = suspend (entryId: String?) -> EntryForm?

/** Persists a new INCOME or EXPENSE entry. */
typealias SaveNewTransaction = suspend (LedgerEntry) -> Unit

/**
 * State holder for the add-entry form.
 *
 * Create mode starts in [AddEntryUiState.Editing] immediately, with no options: the keypad has to
 * work from the first frame, and the options (and with them the default account) arrive a moment
 * later. That load writes only [AddEntryUiState.Editing.options] and fills the account when none
 * was chosen yet, so nothing typed in the meantime is overwritten.
 *
 * Two identifiers are drawn once per draft and reused by every attempt to save it: the entry's and
 * its posting's. A retry after a failure whose outcome is unknown (the write may have landed)
 * therefore collides on the primary key instead of storing the same money twice. A fresh pair is
 * drawn only after a save succeeded and the form was reset for the next entry.
 */
class AddEntryViewModel(
    private val mode: AddEntryMode,
    private val loadEntryForm: LoadEntryForm,
    private val saveNewTransaction: SaveNewTransaction,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val newId: () -> String = { defaultEntryId() },
) : ViewModel() {

    private val _state = MutableStateFlow<AddEntryUiState>(initialState())
    val state: StateFlow<AddEntryUiState> = _state.asStateFlow()

    private var draftIds = DraftIds(entryId = newId(), postingId = newId())

    /**
     * The save currently running, if any. It is the ONLY thing that stops a second tap from
     * storing a second entry: [AddEntryUiState.Editing.isSaving] is display state for the buttons
     * and is deliberately not consulted, so removing this guard cannot be masked by it.
     */
    private var saveInFlight: Job? = null

    init {
        when (mode) {
            AddEntryMode.Create -> loadOptions()
        }
    }

    /** Starts over from an empty form after the options failed to load. */
    fun retry() {
        if (_state.value !is AddEntryUiState.Failed) return
        _state.value = initialState()
        loadOptions()
    }

    fun onKey(key: KeypadKey) = edit { current ->
        val maxFractionDigits = current.selectedDecimalPlaces() ?: DEFAULT_FRACTION_DIGITS
        current.copy(draft = current.draft.copy(amountText = KeypadInput.apply(current.draft.amountText, key, maxFractionDigits)))
    }

    fun updateType(type: EntryKind) = edit { current ->
        // A category that does not fit the new type would be invisible in the picker yet still
        // saved, so it goes. One that fits both stays.
        val category = current.options.categories.firstOrNull { it.id == current.draft.categoryId }
        val keepCategory = category != null && (category.kind == CategoryKind.BOTH || category.kind == type.categoryKind())
        current.copy(
            type = type,
            draft = if (keepCategory) current.draft else current.draft.copy(categoryId = null),
        )
    }

    fun updateAccount(accountId: String) = edit { it.copy(draft = it.draft.copy(accountId = accountId)) }

    fun updateCategory(categoryId: String?) = edit { it.copy(draft = it.draft.copy(categoryId = categoryId)) }

    fun updateSource(sourceId: String?) = edit { it.copy(draft = it.draft.copy(sourceId = sourceId)) }

    fun updatePayee(payee: String) = edit { it.copy(draft = it.draft.copy(payee = payee)) }

    fun updateNote(note: String) = edit { it.copy(draft = it.draft.copy(note = note)) }

    fun updateDate(occurredAt: Instant) = edit { it.copy(draft = it.draft.copy(occurredAt = occurredAt)) }

    fun save() = submit(addAnother = false)

    /** Saves, then resets the form for the next entry instead of closing it. */
    fun saveAndAddAnother() = submit(addAnother = true)

    private fun initialState(): AddEntryUiState.Editing {
        val draft = EntryDraft(occurredAt = clock.now())
        return AddEntryUiState.Editing(
            mode = mode,
            type = EntryKind.EXPENSE,
            draft = draft,
            options = EMPTY_OPTIONS,
            validation = AddEntryValidation.of(draft, EMPTY_OPTIONS, today(), timeZone),
        )
    }

    private fun loadOptions() {
        viewModelScope.launch {
            try {
                val form = loadEntryForm(null)
                if (form == null) _state.value = AddEntryUiState.Failed else onOptionsLoaded(form)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = AddEntryUiState.Failed
            }
        }
    }

    private fun onOptionsLoaded(form: EntryForm) {
        val current = _state.value as? AddEntryUiState.Editing ?: return
        // The account is defaulted only if none was chosen: the user may have picked one (or
        // typed against the fallback precision) while the options were still on their way.
        val accountId = current.draft.accountId ?: form.accounts.firstOrNull { !it.isArchived }?.id
        _state.value = current.copy(
            options = form,
            draft = current.draft.copy(accountId = accountId),
        ).revalidated()
    }

    /**
     * Applies [transform] to the form, re-derives its validation and drops any previous save
     * failure. A no-op unless the form is open for editing and no save is running: while one is,
     * the draft has to stay exactly what was handed to the repository.
     */
    private fun edit(transform: (AddEntryUiState.Editing) -> AddEntryUiState.Editing) {
        val current = _state.value
        if (current !is AddEntryUiState.Editing || current.isSaving) return
        _state.value = transform(current).copy(saveError = null).revalidated()
    }

    private fun submit(addAnother: Boolean) {
        val current = _state.value
        if (current !is AddEntryUiState.Editing || !current.validation.isValid) return
        if (saveInFlight?.isActive == true) return

        _state.value = current.copy(isSaving = true, saveError = null)
        saveInFlight = viewModelScope.launch {
            try {
                saveNewTransaction(current.toEntry(draftIds))
                if (addAnother) {
                    draftIds = DraftIds(entryId = newId(), postingId = newId())
                    _state.value = current.resetForNextEntry()
                } else {
                    _state.value = AddEntryUiState.Saved
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = current.copy(isSaving = false, saveError = AddEntrySaveError.Unexpected)
            }
        }
    }

    /** Keeps what the next entry most likely shares (type, account, date) and clears the rest. */
    private fun AddEntryUiState.Editing.resetForNextEntry(): AddEntryUiState.Editing = copy(
        draft = EntryDraft(accountId = draft.accountId, occurredAt = draft.occurredAt),
        isSaving = false,
        saveError = null,
    ).revalidated()

    private fun AddEntryUiState.Editing.toEntry(ids: DraftIds): LedgerEntry {
        val account = checkNotNull(options.accounts.firstOrNull { it.id == draft.accountId }) { "validated draft has an account" }
        val magnitude = checkNotNull(KeypadInput.toDecimalOrNull(draft.amountText)) { "validated draft has an amount" }
        return LedgerEntry(
            id = ids.entryId,
            entryType = if (type == EntryKind.INCOME) EntryType.INCOME else EntryType.EXPENSE,
            postings = listOf(
                Posting(
                    id = ids.postingId,
                    ledgerEntryId = ids.entryId,
                    accountId = account.id,
                    // An expense takes money out of the account, an income puts it in.
                    amount = if (type == EntryKind.INCOME) magnitude else magnitude.negate(),
                    currency = account.currency,
                ),
            ),
            occurredAt = draft.occurredAt,
            recordedAt = clock.now(),
            payee = draft.payee.asOptionalText(),
            note = draft.note.asOptionalText(),
            categoryId = draft.categoryId,
            incomeSourceId = draft.sourceId,
        )
    }

    private fun AddEntryUiState.Editing.revalidated(): AddEntryUiState.Editing =
        copy(validation = AddEntryValidation.of(draft, options, today(), timeZone))

    private fun AddEntryUiState.Editing.selectedDecimalPlaces(): Int? =
        options.accounts.firstOrNull { it.id == draft.accountId }
            ?.let { CurrencyDefinition.forCode(it.currency.value).decimalPlaces }

    private fun today() = clock.now().toLocalDateTime(timeZone).date

    private fun EntryKind.categoryKind() = when (this) {
        EntryKind.INCOME -> CategoryKind.INCOME
        EntryKind.EXPENSE -> CategoryKind.EXPENSE
    }

    private data class DraftIds(val entryId: String, val postingId: String)

    private companion object {
        /**
         * Precision the keypad assumes until an account is known. Two is what almost every
         * currency in the catalogue uses; if the account that arrives has fewer, validation
         * reports it rather than the keypad having guessed wrong silently.
         */
        const val DEFAULT_FRACTION_DIGITS = 2

        val EMPTY_OPTIONS = EntryForm(entry = null, accounts = emptyList(), categories = emptyList(), sources = emptyList())
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun defaultEntryId(): String = Uuid.random().toString()
