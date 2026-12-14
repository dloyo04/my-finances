package com.myfinances.feature.budgets

import com.myfinances.budgets.domain.BudgetMonthRow
import com.myfinances.budgets.domain.UnbudgetedCategory
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

data class BudgetsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: LocalDate,
    val baseCurrency: CurrencyCode = CurrencyCode("USD"),
    val readyToAssign: Money = Money.zero(CurrencyCode("USD")),
    val totalAssigned: Money = Money.zero(CurrencyCode("USD")),
    val totalSpent: Money = Money.zero(CurrencyCode("USD")),
    val totalRemaining: Money = Money.zero(CurrencyCode("USD")),
    val overallPercentSpent: Int = 0,
    /** Fraction [0f..1f] of the selected month elapsed so far (for Cashew-style pace tick). */
    val monthElapsedFraction: Float = 0f,
    /** Days left in selected month (>=1 for current month, 0 for past, total days for future). */
    val daysRemainingInMonth: Int = 0,
    /** Safe daily spend = max(0, totalRemaining) / daysRemainingInMonth. */
    val safeDailySpend: Money? = null,
    val rows: List<BudgetMonthRow> = emptyList(),
    val unbudgetedCategories: List<UnbudgetedCategory> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
