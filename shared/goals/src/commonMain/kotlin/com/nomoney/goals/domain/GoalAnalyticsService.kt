package com.nomoney.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.money.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Pure projection over historical [GoalContribution]s toward a [SavingsGoal]'s target.
 *
 * Takes all data as parameters — no internal `Clock` or I/O — mirroring
 * `ExchangeRateService`/reporting-services' pattern (`ProfitAndLossService.summarize`,
 * `DashboardService.summarize`) so it stays directly unit-testable with in-memory fixtures.
 */
class GoalAnalyticsService {

    private companion object {
        val DIVISION_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 8L)
        val CEILING_MONTHS_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.CEILING, scale = 0L)
    }

    /**
     * @param goal the goal being projected.
     * @param currentAmount the goal's resolved current amount (manual sum or linked live
     *                       balance — caller resolves which, see `CalculateGoalProgressUseCase`).
     * @param contributions historical contributions used to derive the average monthly rate.
     *                       For a LINKED goal, callers may pass an empty list if no manual
     *                       contribution history exists — the projection then reports a zero
     *                       rate and no estimated date, which is an honest "not enough data"
     *                       answer rather than a fabricated one.
     * @param asOf the reference "today" the projection counts forward from.
     */
    fun project(
        goal: SavingsGoal,
        currentAmount: Money,
        contributions: List<GoalContribution>,
        asOf: LocalDate,
    ): GoalProjection {
        require(currentAmount.currency == goal.targetAmount.currency && contributions.all { it.delta.currency == goal.targetAmount.currency }) {
            "Goal projection requires amounts in the target currency"
        }
        if (contributions.isEmpty()) {
            return GoalProjection(
                averageMonthlyContribution = Money.zero(goal.targetAmount.currency),
                estimatedCompletionDate = null,
            )
        }

        val distinctMonthsObserved = contributions
            .map { c -> c.createdAt.toLocalDateTime(TimeZone.UTC).date.let { it.year * 12 + it.monthNumber } }
            .distinct()
            .size
            .coerceAtLeast(1)

        val totalContributed = contributions.fold(BigDecimal.ZERO) { acc, c -> acc.add(c.delta.amount) }
        val averageMonthly = Money(
            totalContributed.divide(BigDecimal.fromInt(distinctMonthsObserved), DIVISION_MODE),
            goal.targetAmount.currency,
        )

        val remaining = goal.targetAmount.amount.subtract(currentAmount.amount)
        val estimatedCompletionDate = when {
            remaining.compareTo(BigDecimal.ZERO) <= 0 -> asOf
            averageMonthly.amount.compareTo(BigDecimal.ZERO) <= 0 -> null
            else -> {
                val monthsNeeded = remaining.divide(averageMonthly.amount, CEILING_MONTHS_MODE).intValue(exactRequired = false)
                asOf.plus(DatePeriod(months = monthsNeeded))
            }
        }

        return GoalProjection(averageMonthly, estimatedCompletionDate)
    }
}

/** Result of [GoalAnalyticsService.project]: the observed contribution rate and ETA. */
data class GoalProjection(
    val averageMonthlyContribution: Money,
    val estimatedCompletionDate: LocalDate?,
)
