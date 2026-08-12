package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode

/**
 * Everything the Edit Transaction screen needs to render a form and later save it.
 *
 * Unlike [TransactionDetail], [entry] is the RAW [LedgerEntry], not a display projection.
 * `LedgerEntryRepository.update` is a full replace, so the edit form must be able to rebuild
 * a valid entry via `existing.copy(...)` without silently dropping any field the detail DTO
 * never carried (`externalId`, `sourceOfEntry`, `recurringOccurrenceId`, `incomeSourceId`,
 * `debtInfo`, posting ids).
 */
data class TransactionEditForm(
    val entry: LedgerEntry,
    val accounts: List<AccountOption>,
    val categories: List<CategoryOption>,
)

/**
 * One selectable row of the account picker.
 *
 * The list is active-accounts-only, EXCEPT the entry's own account is always present even when
 * archived — otherwise the picker would show no valid current selection for an entry that
 * already points at an archived account.
 */
data class AccountOption(
    val id: String,
    val name: String,
    val currency: CurrencyCode,
    val isArchived: Boolean,
)

/**
 * One selectable row of the category picker. Same active-plus-entry's-own rule as [AccountOption].
 */
data class CategoryOption(
    val id: String,
    val name: String,
    val icon: String?,
    val isArchived: Boolean,
)
