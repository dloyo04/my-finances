package com.myfinances.reporting.usecase

import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.DashboardHomeService
import com.myfinances.reporting.domain.DashboardService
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
) {

    suspend operator fun invoke(from: LocalDate, to: LocalDate): DashboardHome {
        val accounts = accountRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()
        val baseCurrency = baseCurrencyConfig.baseCurrency

        val summary = dashboardService.summarize(accounts, entries, from, to, baseCurrency)
        val profitAndLoss = profitAndLossService.summarize(
            entries = entries,
            categories = categories,
            from = from,
            to = to,
            reportingCurrency = baseCurrency,
            debtFilter = DebtFilter.ALL,
        )

        return dashboardHomeService.build(summary, profitAndLoss, entries)
    }
}
