package com.myfinances.reporting.usecase

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.domain.ActiveProfileConfig
import com.myfinances.ledger.domain.AlertLevel
import com.myfinances.ledger.domain.BalanceAlertService
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.DashboardHomeService
import com.myfinances.reporting.domain.DashboardService
import com.myfinances.reporting.domain.LowBalanceAlert
import com.myfinances.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * I/O wrapper around [DashboardHomeService]: fetches accounts, ledger entries, and categories
 * once, then delegates to the existing pure aggregation functions. Mirrors
 * [com.myfinances.reporting.usecase.CalculateNetWorthUseCase]'s fetch-then-delegate shape.
 *
 * The reporting currency always comes from [baseCurrencyConfig] — never a caller-supplied
 * parameter — so every dashboard section is consolidated in the same currency the rest of the
 * app already treats as authoritative.
 *
 * [profitAndLossService] is called with [DebtFilter.ALL] explicitly (its own default is
 * `EXCLUDE_DEBT`) so the category breakdown never disagrees with [DashboardService.summarize],
 * which already computes the hero total under `DebtFilter.ALL`.
 */
class GetDashboardHomeUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val baseCurrencyConfig: BaseCurrencyConfig,
    private val dashboardService: DashboardService,
    private val profitAndLossService: ProfitAndLossService,
    private val dashboardHomeService: DashboardHomeService = DashboardHomeService(),
    private val activeProfileConfig: ActiveProfileConfig = ActiveProfileConfig(initialProfileId = null),
) {

    suspend operator fun invoke(from: LocalDate, to: LocalDate): DashboardHome {
        val allAccounts = accountRepository.getAll().first()
        val allEntries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()
        val baseCurrency = baseCurrencyConfig.baseCurrency

        val activeProfileId = activeProfileConfig.activeProfileId
        val accounts = if (activeProfileId == null) {
            allAccounts
        } else {
            allAccounts.filter { it.profileId == activeProfileId }
        }
        val entries = if (activeProfileId == null) {
            allEntries
        } else {
            val allowedAccountIds = accounts.map { it.id }.toSet()
            allEntries.filter { entry -> entry.postings.any { it.accountId in allowedAccountIds } }
        }

        val summary = dashboardService.summarize(accounts, entries, from, to, baseCurrency)
        val profitAndLoss = profitAndLossService.summarize(
            entries = entries,
            categories = categories,
            from = from,
            to = to,
            reportingCurrency = baseCurrency,
            debtFilter = DebtFilter.ALL,
        )

        val alertService = BalanceAlertService()
        val accountsById = accounts.associateBy { it.id }
        val alerts = summary.accountBalances.mapNotNull { accountBalance ->
            val account = accountsById[accountBalance.accountId] ?: return@mapNotNull null
            if (account.archivedAt != null) return@mapNotNull null
            val minBalance = account.minimumBalance ?: return@mapNotNull null
            val level = alertService.classify(account, accountBalance.balance) ?: return@mapNotNull null
            if (level == AlertLevel.WARNING || level == AlertLevel.CRITICAL) {
                LowBalanceAlert(
                    accountId = account.id,
                    accountName = account.name,
                    currentBalance = accountBalance.balance,
                    minimumBalance = minBalance,
                    level = level,
                )
            } else {
                null
            }
        }

        return dashboardHomeService.build(
            summary = summary,
            profitAndLoss = profitAndLoss,
            entries = entries,
            accountNamesById = allAccounts.associate { it.id to it.name },
            categoryNamesById = categories.associate { it.id to it.name },
            categoryIconsById = categories.associate { it.id to it.icon },
            categoryColorsById = categories.associate { it.id to it.color },
        ).copy(lowBalanceAlerts = alerts)
    }
}
