package com.nomoney.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

/**
 * The whole budgets screen's read model for one month: Ready-to-Assign plus one
 * [BudgetMonthRow] per assigned budget, in the shape `GetBudgetMonthViewUseCase` returns.
 */
data class BudgetMonthView(
    val month: LocalDate,
    val readyToAssign: Money,
    val rows: List<BudgetMonthRow>,
    val excludesOtherCurrencies: Boolean = false,
)

/**
 * One category's budget row for a month view: the assigned limit, the amount spent
 * against it, and the derived [status] a screen colors without recomputing the thresholds
 * itself.
 *
 * [isCategoryArchived] lets a budget whose category was later archived still render — the
 * budget itself is not archived, only its category, and the row must not silently vanish.
 */
data class BudgetMonthRow(
    val budgetId: String,
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String?,
    val categoryColor: String?,
    val isCategoryArchived: Boolean,
    val assigned: Money,
    val spent: Money,
    val percentSpent: BigDecimal,
    val status: BudgetStatus,
)

/**
 * A row's spend status relative to its assigned limit: [Over] once spend exceeds the
 * limit, [Warn] once it reaches 90% of it, [Ok] otherwise. A zero-limit budget is [Over]
 * the moment anything is spent against it (there is no percentage to threshold against),
 * and [Ok] while it stays at zero.
 */
enum class BudgetStatus {
    Ok,
    Warn,
    Over,
}
