package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import kotlinx.datetime.Instant

/**
 * A single contribution (or withdrawal, via a negative [delta]) toward a MANUAL-mode
 * [SavingsGoal]. Never recorded against a LINKED goal — see `RecordGoalContributionUseCase`.
 *
 * Invariant: [delta] must not be zero.
 */
data class GoalContribution(
    val id: String,
    val goalId: String,
    val delta: Money,
    val note: String? = null,
    val source: ContributionSource = ContributionSource.MANUAL,
    val relatedTransactionId: String? = null,
    val createdAt: Instant,
) {
    init {
        require(delta.amount.compareTo(BigDecimal.ZERO) != 0) {
            "GoalContribution delta must not be zero"
        }
    }
}
