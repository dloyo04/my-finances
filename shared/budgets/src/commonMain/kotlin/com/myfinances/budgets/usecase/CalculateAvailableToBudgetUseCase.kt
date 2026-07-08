package com.myfinances.budgets.usecase

import com.myfinances.budgets.domain.AvailableToBudgetResult
import com.myfinances.budgets.domain.AvailableToBudgetService
import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.CategoryBreakdownEntry
import com.myfinances.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * I/O wrapper around [AvailableToBudgetService]: gathers `Budget` assignment rows,
 * category spend via [ProfitAndLossService] (split entries already flow through
 * automatically, since the P&L breakdown attributes each allocation to its own category),
 * and eligible account balances (only liquid, non-archived, base-currency accounts count),
 * then delegates to the pure calculation. Mirrors
 * [com.myfinances.reporting.usecase.CalculateNetWorthUseCase]'s fetch-then-delegate shape.
 */
class CalculateAvailableToBudgetUseCase(
    private val budgetRepository: BudgetRepository,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val profitAndLossService: ProfitAndLossService,
    private val availableToBudgetService: AvailableToBudgetService = AvailableToBudgetService(),
    private val balanceService: BalanceService = BalanceService(),
) {

    /**
     * [baseCurrency] defaults to USD, the app's fixed reporting currency (not a
     * per-user setting — see README "Base reporting currency"). Same default
     * used by [com.myfinances.reporting.usecase.CalculateNetWorthUseCase].
     */
    suspend operator fun invoke(
        targetMonth: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
    ): AvailableToBudgetResult {
        val budgets = budgetRepository.getAll().first().filter { it.month <= targetMonth }
        val categoryIds = budgets.map { it.categoryId }.toSet()

        val assignedByMonth = budgets
            .groupBy({ it.month }, { it.categoryId to it.limit })
            .mapValues { (_, pairs) -> pairs.toMap() }

        val spentByMonth = if (categoryIds.isEmpty()) {
            emptyMap()
        } else {
            monthsBetween(budgets.minOf { it.month }, targetMonth)
                .associateWith { month -> spentPerCategory(month, categoryIds, baseCurrency) }
        }

        val eligibleAccountBalances = eligibleAccountBalances(baseCurrency)

        return availableToBudgetService.summarize(
            targetMonth = targetMonth,
            assignedByMonth = assignedByMonth,
            spentByMonth = spentByMonth,
            eligibleAccountBalances = eligibleAccountBalances,
            baseCurrency = baseCurrency,
        )
    }

    private suspend fun eligibleAccountBalances(baseCurrency: CurrencyCode): List<Money> {
        val accounts = accountRepository.getAll().first()
            .filter { it.isLiquid && it.archivedAt == null && it.currency == baseCurrency }
        val entries = ledgerEntryRepository.getAll().first()
        val postingsWithFlag = entries.flatMap { entry ->
            entry.postings.map { PostingWithArchiveFlag(it, entry.archivedAt != null) }
        }
        return accounts.map { balanceService.calculateBalance(it, postingsWithFlag) }
    }

    private suspend fun spentPerCategory(
        month: LocalDate,
        categoryIds: Set<String>,
        baseCurrency: CurrencyCode,
    ): Map<String, Money> {
        val report = profitAndLossService.getProfitAndLoss(month, lastDayOfMonth(month), baseCurrency)
        return categoryIds.associateWith { categoryId ->
            findCategoryAmount(report.expensesByCategory, categoryId) ?: Money.zero(baseCurrency)
        }
    }

    private fun findCategoryAmount(nodes: List<CategoryBreakdownEntry>, categoryId: String): Money? {
        for (node in nodes) {
            if (node.categoryId == categoryId) return node.amount
            findCategoryAmount(node.children, categoryId)?.let { return it }
        }
        return null
    }

    private fun monthsBetween(first: LocalDate, last: LocalDate): List<LocalDate> {
        val months = mutableListOf<LocalDate>()
        var month = first
        while (month <= last) {
            months += month
            month = nextMonth(month)
        }
        return months
    }

    private fun nextMonth(date: LocalDate): LocalDate =
        if (date.monthNumber == 12) LocalDate(date.year + 1, 1, 1) else LocalDate(date.year, date.monthNumber + 1, 1)

    private fun lastDayOfMonth(firstOfMonth: LocalDate): LocalDate =
        nextMonth(firstOfMonth).minus(DatePeriod(days = 1))
}
