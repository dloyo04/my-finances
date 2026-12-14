package com.nomoney.reporting.usecase

import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.reporting.domain.TransactionListItem
import com.nomoney.reporting.domain.TransactionsListService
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
