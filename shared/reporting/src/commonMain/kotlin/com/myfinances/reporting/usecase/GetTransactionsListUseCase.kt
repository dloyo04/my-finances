package com.myfinances.reporting.usecase

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.reporting.domain.TransactionListItem
import com.myfinances.reporting.domain.TransactionsListService
import kotlinx.coroutines.flow.first

/**
 * I/O wrapper around [TransactionsListService]: fetches accounts, ledger entries, and
 * categories once, then delegates to the pure mapping. Mirrors [GetDashboardHomeUseCase]'s
 * fetch-then-delegate shape.
 */
class GetTransactionsListUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionsListService: TransactionsListService = TransactionsListService(),
) {

    suspend operator fun invoke(): List<TransactionListItem> {
        val accounts = accountRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()

        return transactionsListService.build(entries, accounts, categories)
    }
}
