package com.nomoney.budgets.usecase

import com.nomoney.budgets.domain.Budget
import com.nomoney.budgets.domain.BudgetProgress
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.money.Money
import com.nomoney.reporting.domain.CategoryBreakdownEntry
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Sums postings for a budget's category+month and returns a [BudgetProgress].
 *
 * Reuses `:shared:reporting`'s [ProfitAndLossService] postings-aggregation instead of
 * duplicating category-rollup/period-filter logic: it asks for the P&L over the budget's
 * calendar month and reads the matching node out of `expensesByCategory` (which already
 * rolls up child-category spend into parents, exactly as budgets should treat sub-categories
 * of a budgeted parent category).
 */
class CalculateBudgetSpentUseCase(
    private val budgetRepository: BudgetRepository,
    private val profitAndLossService: ProfitAndLossService,
) {

    sealed class Result {
        data class Calculated(val progress: BudgetProgress) : Result()
        data object BudgetNotFound : Result()
    }

    suspend operator fun invoke(budgetId: String): Result {
        val budget = budgetRepository.getById(budgetId) ?: return Result.BudgetNotFound
        val spent = calculateSpent(budget)
        return Result.Calculated(BudgetProgress(budget, spent))
    }

    private suspend fun calculateSpent(budget: Budget): Money {
        val from = budget.month
        val to = lastDayOfMonth(budget.month)
        val report = profitAndLossService.getProfitAndLoss(from, to, budget.limit.currency)
        return findCategoryAmount(report.expensesByCategory, budget.categoryId)
            ?: Money.zero(budget.limit.currency)
    }

    private fun findCategoryAmount(nodes: List<CategoryBreakdownEntry>, categoryId: String): Money? {
        for (node in nodes) {
            if (node.categoryId == categoryId) return node.amount
            findCategoryAmount(node.children, categoryId)?.let { return it }
        }
        return null
    }

    private fun lastDayOfMonth(firstOfMonth: LocalDate): LocalDate {
        val firstOfNextMonth = if (firstOfMonth.monthNumber == 12) {
            LocalDate(firstOfMonth.year + 1, 1, 1)
        } else {
            LocalDate(firstOfMonth.year, firstOfMonth.monthNumber + 1, 1)
        }
        return firstOfNextMonth.minus(DatePeriod(days = 1))
    }
}
