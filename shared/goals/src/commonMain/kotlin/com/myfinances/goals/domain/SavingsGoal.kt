package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * A savings target the owner is tracking progress toward.
 *
 * Two progress modes, discriminated by [accountId]:
 *  - MANUAL ([accountId] == null): [currentAmount] is the running sum of this goal's
 *    [com.myfinances.goals.domain.GoalContribution.delta] values, maintained by
 *    `RecordGoalContributionUseCase`.
 *  - LINKED ([accountId] != null): [currentAmount] is IGNORED — the goal's real current
 *    amount is always derived live from that account's actual balance via `:shared:ledger`'s
 *    `BalanceService` (see `CalculateGoalProgressUseCase`), never a stale duplicate. The
 *    stored [currentAmount] field only exists so the manual/linked cases share one entity
 *    shape; for a linked goal it is unused and never read for progress purposes.
 *
 * Invariants:
 *  - [name] must be non-blank.
 *  - [targetAmount] must be strictly positive.
 */
data class SavingsGoal(
    val id: String,
    val name: String,
    val targetAmount: Money,
    val currentAmount: Money,
    val targetDate: LocalDate? = null,
    val accountId: String? = null,
    val archivedAt: LocalDate? = null,
) {
    init {
        require(name.isNotBlank()) { "SavingsGoal name must not be blank" }
        require(targetAmount.amount > BigDecimal.ZERO) {
            "SavingsGoal targetAmount must be positive, got ${targetAmount.amount}"
        }
    }

    /** True when this goal's progress is derived live from a linked account's balance. */
    val isLinked: Boolean get() = accountId != null
}
