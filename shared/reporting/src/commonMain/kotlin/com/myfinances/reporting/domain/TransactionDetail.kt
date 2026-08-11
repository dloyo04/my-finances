package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.Money
import kotlin.time.Instant

/**
 * A single entry's full detail data, for the Transaction Detail screen.
 *
 * Carries no rendered copy — `feature/ledger` owns turning [accounts]/[categorization] (and
 * [entryType]) into Spanish text, the same split [TransactionListItem] already draws.
 *
 * Unlike [TransactionListItem], [archivedAt] is always copied through rather than filtered out
 * by the building service: an archived entry deep-linked to directly must still render in full,
 * with the archived state surfaced as a flag rather than a not-found outcome.
 *
 * [amount] is signed and reports the debit leg's posting for a [EntryType.TRANSFER] (the same
 * "sign, not row order, identifies the leg" rule [TransactionListItem] already established) —
 * for every other entry type it is that entry's one posting.
 */
data class TransactionDetail(
    val id: String,
    val entryType: EntryType,
    val payee: String?,
    val note: String?,
    val amount: Money,
    val occurredAt: Instant,
    val recordedAt: Instant,
    val archivedAt: Instant?,
    val accounts: TransactionAccounts,
    val categorization: TransactionCategorization,
    val tags: List<String>,
    val debtInfo: DebtInfo?,
    val reconciliationStatus: ReconciliationStatus,
)

/**
 * The structured account side of a [TransactionDetail] — unlike [TransactionSubtitle], a
 * transfer carries BOTH legs (names, archived flags, and the credit leg's moved amount), since
 * the detail screen renders both a "Desde" and a "Hacia" row rather than one subtitle line.
 */
sealed interface TransactionAccounts {
    data class Single(val name: String, val isArchived: Boolean) : TransactionAccounts
    data class Transfer(
        val fromName: String,
        val fromIsArchived: Boolean,
        val toName: String,
        val toIsArchived: Boolean,
        val movedAmount: Money,
    ) : TransactionAccounts
}

/**
 * The structured categorization side of a [TransactionDetail]. Unlike [TransactionSubtitle.Split],
 * which carries only the account name, [Split] here carries the full per-category breakdown —
 * one [CategoryAllocationLine] per allocation, in the entry's original order.
 */
sealed interface TransactionCategorization {
    data class Categorized(val name: String, val icon: String?, val isArchived: Boolean) : TransactionCategorization
    data class Split(val lines: List<CategoryAllocationLine>) : TransactionCategorization
    data object Uncategorized : TransactionCategorization
}

/** One row of a [TransactionCategorization.Split] breakdown. */
data class CategoryAllocationLine(
    val categoryName: String,
    val icon: String?,
    val isArchived: Boolean,
    val amount: Money,
)
