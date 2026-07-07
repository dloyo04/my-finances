package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.money.Money

/**
 * Pure read model combining a [SavingsGoal]'s target with its resolved [currentAmount] —
 * the manual running sum or the linked account's live balance, whichever applies (resolved
 * by `com.myfinances.goals.usecase.CalculateGoalProgressUseCase` before constructing this).
 * No I/O here — directly unit-testable.
 */
data class GoalProgress(
    val goal: SavingsGoal,
    val currentAmount: Money,
) {
    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /** Target minus current — may be negative if a manual goal overshot its target. */
    val remaining: Money get() = goal.targetAmount - currentAmount

    /** Percentage of the target reached so far. `SavingsGoal.init` guarantees target > 0. */
    val percentComplete: BigDecimal
        get() = currentAmount.amount.multiply(HUNDRED, PERCENT_MODE).divide(goal.targetAmount.amount, PERCENT_MODE)

    /** True once [currentAmount] has reached or exceeded the goal's target. */
    val isComplete: Boolean get() = currentAmount.amount.compareTo(goal.targetAmount.amount) >= 0
}
