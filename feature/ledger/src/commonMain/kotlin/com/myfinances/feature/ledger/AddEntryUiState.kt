package com.myfinances.feature.ledger

import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.reporting.domain.EntryForm
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * How the form was opened. Only creation exists today; the sealed shape is what makes the
 * ViewModel's `when (mode)` exhaustive, so the day another way in is added the compiler lists
 * every place that has to decide what it means.
 */
sealed interface AddEntryMode {
    data object Create : AddEntryMode
}

/** What the entry being typed is. Drives the title, the colour role and which fields apply. */
enum class EntryKind {
    INCOME,
    EXPENSE,
}

/** The kind of category an entry of this type can be filed under, before the BOTH kind that fits either. */
internal fun EntryKind.categoryKind(): CategoryKind = when (this) {
    EntryKind.INCOME -> CategoryKind.INCOME
    EntryKind.EXPENSE -> CategoryKind.EXPENSE
}

/**
 * Everything the user has typed or picked, and nothing that was loaded.
 *
 * Kept apart from [EntryForm] on purpose: the options arrive asynchronously and a form that
 * merged the two would have the late arrival overwrite what was already typed. [amountText] is
 * keypad text (see [KeypadInput]), so a half-typed "12." survives between keys.
 *
 * [occurredAt] starts as the moment the form opened and is replaced by whole days from the date
 * picker.
 */
data class EntryDraft(
    val amountText: String = "",
    val accountId: String? = null,
    val categoryId: String? = null,
    val sourceId: String? = null,
    val payee: String = "",
    val note: String = "",
    val occurredAt: Instant,
)

/** Why a save attempt did not reach [AddEntryUiState.Saved]. */
sealed interface AddEntrySaveError {
    /**
     * The entry could not be assembled or stored. One reason for both, because neither is
     * something the user can act on beyond trying again, and every typed value is still there.
     */
    data object Unexpected : AddEntrySaveError
}

/** Screen state for the add-entry form. */
sealed interface AddEntryUiState {

    /** The options could not be loaded, so there is nothing to pick an account from. */
    data object Failed : AddEntryUiState

    /** Terminal: the entry was stored and the route closes the form. */
    data object Saved : AddEntryUiState

    /**
     * The form, usable from the first frame: the keypad works while [options] is still empty and
     * the account arrives with them.
     *
     * [validation] always describes the current [draft], so "Guardar" is enabled by reading
     * [AddEntryValidation.isValid] and never by re-deriving anything.
     *
     * [today] is the user's current day, refreshed on every change. The screen needs it to word
     * the date ("Hoy") and to cap the date picker, and reading it from here keeps both on the
     * same clock the validation already uses.
     */
    data class Editing(
        val mode: AddEntryMode,
        val type: EntryKind,
        val draft: EntryDraft,
        val options: EntryForm,
        val validation: AddEntryValidation,
        val today: LocalDate,
        val isSaving: Boolean = false,
        val saveError: AddEntrySaveError? = null,
    ) : AddEntryUiState
}
