package com.myfinances.reporting.domain

import com.myfinances.categorization.domain.Category
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.Money

/**
 * Pure mapping feeding the Transaction Detail screen: maps ONE [LedgerEntry] (+ resolved
 * account/category context) into a [TransactionDetail]. No I/O — mirrors [TransactionsListService]'s
 * pattern; [com.myfinances.reporting.usecase.GetTransactionDetailUseCase] is the only
 * fetch-then-delegate wrapper around it.
 *
 * Deliberate divergence from [TransactionsListService.build]: this service applies NO
 * `archivedAt` filter. An archived entry deep-linked to directly still maps to a full
 * [TransactionDetail], with [LedgerEntry.archivedAt] copied straight through as a flag rather
 * than causing an empty/absent result.
 */
class TransactionDetailService {

    fun build(
        entry: LedgerEntry,
        accountsById: Map<String, Account>,
        categoriesById: Map<String, Category>,
    ): TransactionDetail {
        // the debit leg identifies the posting to report: for a single-posting entry it's the
        // only posting; for a transfer, sign — not row order, which Room never guarantees — is
        // what actually identifies which leg is the debit
        val debitPosting = entry.postings.minBy { it.amount }
        val creditPosting = entry.postings.maxBy { it.amount }

        val accounts = if (entry.entryType == EntryType.TRANSFER) {
            val (fromName, fromIsArchived) = resolveAccount(accountsById, debitPosting.accountId)
            val (toName, toIsArchived) = resolveAccount(accountsById, creditPosting.accountId)
            TransactionAccounts.Transfer(
                fromName = fromName,
                fromIsArchived = fromIsArchived,
                toName = toName,
                toIsArchived = toIsArchived,
                movedAmount = Money(creditPosting.amount, creditPosting.currency),
            )
        } else {
            val (name, isArchived) = resolveAccount(accountsById, debitPosting.accountId)
            TransactionAccounts.Single(name = name, isArchived = isArchived)
        }

        val categorization = buildCategorization(entry, categoriesById)

        return TransactionDetail(
            id = entry.id,
            entryType = entry.entryType,
            payee = entry.payee,
            note = entry.note,
            amount = Money(debitPosting.amount, debitPosting.currency),
            occurredAt = entry.occurredAt,
            recordedAt = entry.recordedAt,
            archivedAt = entry.archivedAt,
            accounts = accounts,
            categorization = categorization,
            tags = entry.tags,
            debtInfo = entry.debtInfo,
            reconciliationStatus = entry.reconciliationStatus,
        )
    }

    private fun resolveAccount(accountsById: Map<String, Account>, accountId: String): Pair<String, Boolean> {
        // an unresolvable id (deleted since the entry was recorded) falls back to an empty
        // name rather than throwing, same "never crash on a stale reference" rule the list
        // service already follows
        val account = accountsById[accountId] ?: return "" to false
        return account.name to (account.archivedAt != null)
    }

    private fun buildCategorization(
        entry: LedgerEntry,
        categoriesById: Map<String, Category>,
    ): TransactionCategorization {
        if (entry.categoryAllocations.size >= 2) {
            return TransactionCategorization.Split(
                lines = entry.categoryAllocations.map { allocation -> buildAllocationLine(allocation, categoriesById) },
            )
        }

        // an unresolvable category id (deleted since the entry was recorded) falls back to
        // uncategorized rather than throwing, same rule the list service already follows
        val category = entry.categoryId?.let { categoriesById[it] } ?: return TransactionCategorization.Uncategorized
        return TransactionCategorization.Categorized(
            name = category.name,
            icon = category.icon,
            isArchived = category.archivedAt != null,
        )
    }

    private fun buildAllocationLine(
        allocation: CategoryAllocation,
        categoriesById: Map<String, Category>,
    ): CategoryAllocationLine {
        val category = categoriesById[allocation.categoryId]
        return CategoryAllocationLine(
            categoryName = category?.name.orEmpty(),
            icon = category?.icon,
            isArchived = category?.archivedAt != null,
            amount = allocation.amount,
        )
    }
}
