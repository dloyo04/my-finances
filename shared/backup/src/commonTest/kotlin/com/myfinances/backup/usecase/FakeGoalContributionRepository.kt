package com.myfinances.backup.usecase

import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.repository.GoalContributionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** In-memory fake of [GoalContributionRepository] for backup-module unit tests. */
class FakeGoalContributionRepository(
    initialContributions: List<GoalContribution> = emptyList(),
) : GoalContributionRepository {

    private val contributions = linkedMapOf<String, GoalContribution>().apply {
        initialContributions.forEach { put(it.id, it) }
    }

    override suspend fun create(contribution: GoalContribution) {
        contributions[contribution.id] = contribution
    }

    override suspend fun getById(id: String): GoalContribution? = contributions[id]

    override fun getForGoal(goalId: String): Flow<List<GoalContribution>> =
        flowOf(contributions.values.filter { it.goalId == goalId })

    override fun getAll(): Flow<List<GoalContribution>> = flowOf(contributions.values.toList())
}
