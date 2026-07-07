package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.money.Money

/**
 * Pure read model combining a [Budget]'s limit with its computed [spent] amount for the
 * month. No I/O here — callers supply [spent] (typically from
 * `com.myfinances.budgets.usecase.CalculateBudgetSpentUseCase`), so this stays directly
 * unit-testable without a database, mirroring `PeriodComparison`'s pattern in `:shared:reporting`.
 *
 * [budget].limit and [spent] MUST share the same currency — `Money.minus` already enforces
 * this via `CurrencyMismatchException`.
 */
data class BudgetProgress(
    val budget: Budget,
    val spent: Money,
) {
    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /** Limit minus spent — negative when the budget is over its limit. */
    val remaining: Money get() = budget.limit - spent

    /** Percentage of the limit already spent. Budget's `init` guarantees limit > 0. */
    val percentUsed: BigDecimal
        get() = spent.amount.multiply(HUNDRED, PERCENT_MODE).divide(budget.limit.amount, PERCENT_MODE)

    /** True once [spent] has reached or exceeded [budget]'s limit. */
    val isOverBudget: Boolean get() = spent.amount.compareTo(budget.limit.amount) >= 0
}
