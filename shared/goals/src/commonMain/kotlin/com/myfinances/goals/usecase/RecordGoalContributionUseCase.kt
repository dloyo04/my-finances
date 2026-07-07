package com.myfinances.goals.usecase

import com.myfinances.goals.domain.ContributionSource
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.money.Money
import kotlinx.datetime.Instant

/**
 * Records a manual contribution (or withdrawal, via a negative [Money] delta) toward a
 * savings goal.
 *
 * Rejects LINKED goals ([com.myfinances.goals.domain.SavingsGoal.accountId] != null):
 * a linked goal's current amount is always derived live from its account's real balance
 * (§3 of the delta spec, mirrored from the domain design's per-source balance rule), so a
 * manual [GoalContribution] recorded against it would never actually move the number the
 * owner sees — it would just be dead, confusing data. To change a linked goal's progress,
 * the owner posts a real transaction against the linked account instead.
 */
class RecordGoalContributionUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val goalContributionRepository: GoalContributionRepository,
) {

    sealed class Result {
        /** The contribution was recorded. */
        data class Recorded(val contribution: GoalContribution) : Result()

        /** No goal exists with the given id. */
        data object GoalNotFound : Result()

        /** The referenced goal is archived. */
        data object ArchivedGoal : Result()

        /** The referenced goal is LINKED — manual contributions are not accepted for it. */
        data object LinkedGoal : Result()

        /** The proposed delta is zero. */
        data object InvalidDelta : Result()
    }

    suspend operator fun invoke(
        id: String,
        goalId: String,
        delta: Money,
        note: String? = null,
        source: ContributionSource = ContributionSource.MANUAL,
        relatedTransactionId: String? = null,
        createdAt: Instant,
    ): Result {
        val goal = savingsGoalRepository.getById(goalId) ?: return Result.GoalNotFound
        if (goal.archivedAt != null) return Result.ArchivedGoal
        if (goal.isLinked) return Result.LinkedGoal

        val contribution = try {
            GoalContribution(
                id = id,
                goalId = goalId,
                delta = delta,
                note = note,
                source = source,
                relatedTransactionId = relatedTransactionId,
                createdAt = createdAt,
            )
        } catch (e: IllegalArgumentException) {
            return Result.InvalidDelta
        }

        goalContributionRepository.create(contribution)
        return Result.Recorded(contribution)
    }
}
