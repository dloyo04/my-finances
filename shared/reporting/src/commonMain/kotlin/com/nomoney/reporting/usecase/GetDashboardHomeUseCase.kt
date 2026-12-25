package com.nomoney.reporting.usecase

import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.AlertLevel
import com.nomoney.ledger.domain.BalanceAlertService
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.reporting.domain.DashboardHome
import com.nomoney.reporting.domain.DashboardHomeService
import com.nomoney.reporting.domain.DashboardService
import com.nomoney.reporting.domain.LowBalanceAlert
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * I/O wrapper around [DashboardHomeService]: fetches accounts, ledger entries, and categories
 * once, then delegates to the existing pure aggregation functions. Mirrors
 * [com.nomoney.reporting.usecase.CalculateNetWorthUseCase]'s fetch-then-delegate shape.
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
    private val debtRepository: DebtRepository? = null,
) {

    suspend operator fun invoke(from: LocalDate, to: LocalDate, linkedEntryIds: Set<String> = emptySet()): DashboardHome {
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
        val resolvedLinkedEntryIds = if (linkedEntryIds.isNotEmpty() || debtRepository == null) {
            linkedEntryIds
        } else {
            debtRepository.observe(activeProfileId).first()
                .flatMap { record -> record.links.map { it.movement.ledgerEntryId } }
                .toSet()
        }

        val summary = dashboardService.summarize(accounts, entries, from, to, baseCurrency, resolvedLinkedEntryIds)
        val profitAndLoss = profitAndLossService.summarize(
            entries = entries,
            categories = categories,
            from = from,
            to = to,
            reportingCurrency = baseCurrency,
            debtFilter = DebtFilter.ALL,
            linkedEntryIds = resolvedLinkedEntryIds,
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
