package com.nomoney.reporting.domain

import com.nomoney.categorization.domain.Category
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.Money

/**
 * Pure aggregation feeding the TransactionsList screen: maps live (unarchived) ledger entries
 * to display-ready [TransactionListItem]s, newest first. No I/O — mirrors [DashboardHomeService]'s
 * pattern; [com.nomoney.reporting.usecase.GetTransactionsListUseCase] is the only
 * fetch-then-delegate wrapper around it.
 */
class TransactionsListService {

    fun build(
        entries: List<LedgerEntry>,
        accounts: List<Account>,
        categories: List<Category>,
    ): List<TransactionListItem> {
        val accountsById = accounts.associateBy { it.id }
        val categoriesById = categories.associateBy { it.id }

        return entries
            .filter { it.archivedAt == null }
            .sortedByDescending { it.occurredAt }
            .map { entry -> buildItem(entry, accountsById, categoriesById) }
    }

    private fun buildItem(
        entry: LedgerEntry,
        accountsById: Map<String, Account>,
        categoriesById: Map<String, Category>,
    ): TransactionListItem {
        // the debit leg identifies the posting to report: for a single-posting entry it's the
        // only posting; for a transfer, sign — not row order, which Room never guarantees — is
        // what actually identifies which leg is the debit
        val debitPosting = entry.postings.minBy { it.amount }
        val category = entry.categoryId?.let { categoriesById[it] }

        return TransactionListItem(
            id = entry.id,
            entryType = entry.entryType,
            payee = entry.payee,
            note = entry.note,
            subtitle = buildSubtitle(entry, accountsById, categoriesById, debitPosting),
            amount = Money(debitPosting.amount, debitPosting.currency),
            occurredAt = entry.occurredAt,
            tagCount = entry.tags.size,
            tags = entry.tags,
            debtInfo = entry.debtInfo,
            reconciliationStatus = entry.reconciliationStatus,
            categoryIcon = category?.icon,
            categoryColor = category?.color,
            accounts = entry.postings.mapNotNull { posting ->
                accountsById[posting.accountId]?.let { TransactionAccount(it.id, it.name) }
            }.distinctBy { it.id },
        )
    }

    private fun buildSubtitle(
        entry: LedgerEntry,
        accountsById: Map<String, Account>,
        categoriesById: Map<String, Category>,
        debitPosting: Posting,
    ): TransactionSubtitle {
        if (entry.entryType == EntryType.TRANSFER) {
            val fromPosting = entry.postings.minBy { it.amount }
            val toPosting = entry.postings.maxBy { it.amount }
            return TransactionSubtitle.Transfer(
                fromAccountName = accountsById[fromPosting.accountId]?.name.orEmpty(),
                toAccountName = accountsById[toPosting.accountId]?.name.orEmpty(),
            )
        }

        val accountName = accountsById[debitPosting.accountId]?.name.orEmpty()

        if (entry.categoryAllocations.size >= 2) {
            return TransactionSubtitle.Split(accountName = accountName)
        }

        // an unresolvable category id (deleted since the entry was recorded) falls back to
        // uncategorized rather than throwing, same "never crash on a stale reference" rule
        // recovered ledger rows already follow at the persistence boundary
        val category = entry.categoryId?.let { categoriesById[it] }
        return if (category != null) {
            TransactionSubtitle.Categorized(categoryName = category.name, accountName = accountName)
        } else {
            TransactionSubtitle.Uncategorized(accountName = accountName)
        }
    }
}
