package com.myfinances.reporting.domain

import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money

/**
 * Everything the entry form needs to render its pickers and, when editing, to prefill itself.
 *
 * [entry] is the RAW [LedgerEntry], not a display projection, and is `null` when the form is
 * opened to create one. `LedgerEntryRepository.update` is a full replace, so an edit has to
 * rebuild a valid entry with `existing.copy(...)` without silently dropping a field a
 * projection never carried (`externalId`, `sourceOfEntry`, `recurringOccurrenceId`, posting
 * ids, the debt status).
 *
 * Each option list is active rows only, plus the edited entry's own references even when
 * archived: without them the form would have no valid current selection to show for an entry
 * that already points at an archived row. Options of every category kind are included; the
 * form narrows them to the entry type being edited.
 */
data class EntryForm(
    val entry: LedgerEntry?,
    val accounts: List<EntryAccountOption>,
    val categories: List<EntryCategoryOption>,
    val sources: List<EntrySourceOption>,
)

/**
 * One row of the account picker. [balance] is the account's real current balance (every live
 * entry, debt-marked or not) in the account's own [currency], so the form can show what is
 * actually available to move.
 */
data class EntryAccountOption(
    val id: String,
    val name: String,
    val currency: CurrencyCode,
    val balance: Money,
    val isArchived: Boolean,
)

/**
 * One row of the category picker. [parentName] is the parent's name for a subcategory (read
 * even when the parent is archived, so the path is never truncated) and `null` for a root.
 */
data class EntryCategoryOption(
    val id: String,
    val name: String,
    val parentName: String?,
    val kind: CategoryKind,
    val icon: String?,
    val color: String?,
    val isArchived: Boolean,
)

/** One row of the income-source picker. */
data class EntrySourceOption(
    val id: String,
    val name: String,
    val isSeparateContext: Boolean,
    val isArchived: Boolean,
)
