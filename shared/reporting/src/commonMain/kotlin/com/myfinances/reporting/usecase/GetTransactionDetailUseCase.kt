package com.myfinances.reporting.usecase

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.reporting.domain.TransactionDetail
import com.myfinances.reporting.domain.TransactionDetailService

/**
 * I/O wrapper around [TransactionDetailService]: fetches ONE entry by id, then only the
 * accounts and categories it actually references, before delegating to the pure mapping.
 *
 * Deliberate divergence from [GetTransactionsListUseCase]'s three `getAll()` calls (design D2):
 * a one-record screen must not page in the entire ledger. `getById` also applies no
 * `archivedAt` filter, so an archived entry resolves here exactly like an active one — the
 * archived flag is surfaced on the returned [TransactionDetail], never as a `null` result.
 *
 * Returns `null` if and only if no [com.myfinances.ledger.domain.LedgerEntry] matches [entryId]
 * — that is the single "not found" outcome (design D3); an archived entry is never conflated
 * with it.
 */
class GetTransactionDetailUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionDetailService: TransactionDetailService = TransactionDetailService(),
) {

    suspend operator fun invoke(entryId: String): TransactionDetail? {
        val entry = ledgerEntryRepository.getById(entryId) ?: return null

        val accountIds = entry.postings.map { it.accountId }.distinct()
        val accountsById = accountIds.mapNotNull { id -> accountRepository.getById(id)?.let { id to it } }.toMap()

        val categoryIds = buildSet {
            entry.categoryId?.let { add(it) }
            entry.categoryAllocations.forEach { add(it.categoryId) }
        }
        val categoriesById = categoryIds.mapNotNull { id -> categoryRepository.getById(id)?.let { id to it } }.toMap()

        return transactionDetailService.build(entry, accountsById, categoriesById)
    }
}
