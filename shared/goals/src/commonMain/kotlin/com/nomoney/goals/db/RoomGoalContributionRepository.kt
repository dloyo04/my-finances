package com.nomoney.goals.db

import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.repository.GoalContributionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed adapter for [GoalContributionRepository], delegating to [GoalContributionDao]. */
class RoomGoalContributionRepository(
    private val goalContributionDao: GoalContributionDao,
) : GoalContributionRepository {

    override suspend fun create(contribution: GoalContribution) {
        goalContributionDao.insert(contribution.toEntity())
    }

    override suspend fun getById(id: String): GoalContribution? =
        goalContributionDao.getById(id)?.toDomain()

    override fun getForGoal(goalId: String): Flow<List<GoalContribution>> =
        goalContributionDao.getForGoal(goalId).map { contributions -> contributions.map { it.toDomain() } }

    override fun getAll(): Flow<List<GoalContribution>> =
        goalContributionDao.getAll().map { contributions -> contributions.map { it.toDomain() } }
}
