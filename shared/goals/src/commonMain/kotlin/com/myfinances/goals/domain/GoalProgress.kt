package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.money.CurrencyMismatchException
import com.myfinances.money.Money

/**
 * Pure read model combining a [SavingsGoal]'s target with its resolved [currentAmount] —
 * the manual running sum or the linked account's live balance, whichever applies (resolved
 * by `com.myfinances.goals.usecase.CalculateGoalProgressUseCase` before constructing this).
 * No I/O here — directly unit-testable.
 *
 * [currentAmount] and [SavingsGoal.targetAmount] MUST share a currency. `remaining` already
 * throws [CurrencyMismatchException] on a mismatch via `Money.minus`; this `init` guard
 * closes the same gap for [percentComplete] and [isComplete], which used to read past
 * `Money` into the raw `BigDecimal` amount and silently compute a meaningless percentage
 * instead of failing. `CreateSavingsGoalUseCase`/`EditSavingsGoalUseCase` are the normal
 * guard, refusing a linked goal whose target currency does not match its account before
 * this object is ever built; this `init` is the defensive backstop for a pre-existing
 * inconsistent record.
 */
data class GoalProgress(
    val goal: SavingsGoal,
    val currentAmount: Money,
) {
    init {
        if (currentAmount.currency != goal.targetAmount.currency) {
            throw CurrencyMismatchException(goal.targetAmount.currency, currentAmount.currency)
        }
    }

    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /** Target minus current — may be negative if a manual goal overshot its target. */
    val remaining: Money get() = goal.targetAmount - currentAmount

    /**
     * Percentage of the target reached so far. `SavingsGoal.init` guarantees target > 0;
     * this class's own `init` guarantees `currentAmount` shares the target's currency.
     */
    val percentComplete: BigDecimal
        get() = currentAmount.amount.multiply(HUNDRED, PERCENT_MODE).divide(goal.targetAmount.amount, PERCENT_MODE)

    /** True once [currentAmount] has reached or exceeded the goal's target. */
    val isComplete: Boolean get() = currentAmount.amount.compareTo(goal.targetAmount.amount) >= 0
}
