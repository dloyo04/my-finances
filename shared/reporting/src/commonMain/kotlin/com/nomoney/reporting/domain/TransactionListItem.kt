package com.nomoney.reporting.domain

import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.money.Money
import kotlin.time.Instant

/**
 * A display-ready row for the TransactionsList screen.
 *
 * Carries no rendered copy: [subtitle] is structured data, and `feature/ledger` owns turning
 * it (and [entryType]) into Spanish text — the same split [DashboardHomeService] already draws
 * between raw domain values and `feature/ledger`'s own label lookups.
 *
 * [amount] is signed and reports the debit leg's posting for a [EntryType.TRANSFER] (the same
 * "sign, not row order, identifies the leg" rule [DashboardHomeService.buildRecentEntries]
 * already established) — for every other entry type it is that entry's one posting.
 *
 * [note] exists only to support search; it is never rendered in this pass.
 */
data class TransactionListItem(
    val id: String,
    val entryType: EntryType,
    val payee: String?,
    val note: String?,
    val subtitle: TransactionSubtitle,
    val amount: Money,
    val occurredAt: Instant,
    val tagCount: Int,
    val tags: List<String> = emptyList(),
    val debtInfo: DebtInfo?,
    val reconciliationStatus: ReconciliationStatus,
    val categoryIcon: String? = null,
    val categoryColor: String? = null,
    val accounts: List<TransactionAccount> = emptyList(),
)

data class TransactionAccount(val id: String, val name: String)

/**
 * The structured shape of a [TransactionListItem]'s subtitle line — never a rendered string,
 * so `:shared:reporting` carries zero UI copy. `feature/ledger` renders each variant.
 */
sealed interface TransactionSubtitle {
    data class Categorized(val categoryName: String, val accountName: String) : TransactionSubtitle
    data class Transfer(val fromAccountName: String, val toAccountName: String) : TransactionSubtitle
    data class Split(val accountName: String) : TransactionSubtitle
    data class Uncategorized(val accountName: String) : TransactionSubtitle
}
