package com.myfinances.reporting.usecase

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.domain.ActiveProfileConfig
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
    private val activeProfileConfig: ActiveProfileConfig = ActiveProfileConfig(initialProfileId = null),
) {

    suspend operator fun invoke(): List<TransactionListItem> {
        val allAccounts = accountRepository.getAll().first()
        val allEntries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()

        val activeProfileId = activeProfileConfig.activeProfileId
        val accounts = if (activeProfileId == null) {
            allAccounts
        } else {
            allAccounts.filter { it.profileId == activeProfileId }
        }
        val entries = if (activeProfileId == null) {
            allEntries
        } else {
            val allowedIds = accounts.map { it.id }.toSet()
            allEntries.filter { entry -> entry.postings.any { it.accountId in allowedIds } }
        }

        return transactionsListService.build(entries, allAccounts, categories)
    }
}
