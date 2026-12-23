package com.nomoney.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.budgets.domain.BudgetMonthRow
import com.nomoney.budgets.domain.BudgetMonthView
import com.nomoney.budgets.domain.BudgetStatus
import com.nomoney.budgets.repository.BudgetRepository
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Builds the budgets screen's month view: Ready-to-Assign plus one [BudgetMonthRow] per
 * assigned budget for [LocalDate]. Reuses [CalculateAvailableToBudgetUseCase] for
 * Ready-to-Assign and each category's spend for the month rather than re-deriving spend
 * a third time — there must be exactly one spend path in the codebase.
 *
 * Categories are read via [CategoryRepository.getAll], not `getActive`, so a budget whose
 * category was later archived still renders its row (flagged by [BudgetMonthRow.isCategoryArchived]).
 */
class GetBudgetMonthViewUseCase(
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val calculateAvailableToBudgetUseCase: CalculateAvailableToBudgetUseCase,
) {

    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
        val NINETY: BigDecimal = BigDecimal.fromInt(90)
    }

    suspend operator fun invoke(
        month: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
    ): BudgetMonthView {
        val budgets = budgetRepository.getForMonth(month).first()
        val categoriesById = categoryRepository.getAll().first().associateBy { it.id }
        val availability = calculateAvailableToBudgetUseCase(month, baseCurrency)
        val availabilityByCurrency = mutableMapOf(baseCurrency to availability)
        for (currency in budgets.map { it.limit.currency }.distinct()) {
            if (currency != baseCurrency) {
                availabilityByCurrency[currency] = calculateAvailableToBudgetUseCase(month, currency)
            }
        }

        val rows = budgets.map { budget ->
            val category = categoriesById[budget.categoryId]
            val spent = availabilityByCurrency.getValue(budget.limit.currency).perCategory
                .firstOrNull { it.categoryId == budget.categoryId }?.spent ?: Money.zero(budget.limit.currency)
            BudgetMonthRow(
                budgetId = budget.id,
                categoryId = budget.categoryId,
                categoryName = category?.name.orEmpty(),
                categoryIcon = category?.icon,
                categoryColor = category?.color,
                isCategoryArchived = category?.archivedAt != null,
                assigned = budget.limit,
                spent = spent,
                percentSpent = percentSpent(spent, budget.limit),
                status = statusOf(spent, budget.limit),
            )
        }

        return BudgetMonthView(month = month, readyToAssign = availability.readyToAssign, rows = rows,
            excludesOtherCurrencies = availability.excludesOtherCurrencies)
    }

    // A zero limit has no meaningful percentage — spending anything against it is still
    // an overspend, so status is derived separately rather than dividing by zero here.
    private fun percentSpent(spent: Money, limit: Money): BigDecimal =
        if (limit.amount.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            spent.amount.multiply(HUNDRED, PERCENT_MODE).divide(limit.amount, PERCENT_MODE)
        }

    private fun statusOf(spent: Money, limit: Money): BudgetStatus {
        if (limit.amount.compareTo(BigDecimal.ZERO) == 0) {
            return if (spent.amount.compareTo(BigDecimal.ZERO) > 0) BudgetStatus.Over else BudgetStatus.Ok
        }
        val percent = percentSpent(spent, limit)
        return when {
            percent.compareTo(HUNDRED) > 0 -> BudgetStatus.Over
            percent.compareTo(NINETY) >= 0 -> BudgetStatus.Warn
            else -> BudgetStatus.Ok
        }
    }
}
