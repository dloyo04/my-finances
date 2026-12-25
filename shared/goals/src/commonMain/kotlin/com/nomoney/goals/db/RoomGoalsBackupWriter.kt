package com.nomoney.goals.db

import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.goals.repository.GoalsBackupWriter

/**
 * Room-backed adapter for [GoalsBackupWriter].
 *
 * [replaceAll] delegates to [GoalsWriteDao.replaceAll], which wipes every existing goal and
 * contribution and inserts the given ones in a single `@Transaction`.
 */
class RoomGoalsBackupWriter(
    private val goalsWriteDao: GoalsWriteDao,
) : GoalsBackupWriter {

    override suspend fun replaceAll(goals: List<SavingsGoal>, contributions: List<GoalContribution>) {
        goalsWriteDao.replaceAll(
            goals = goals.map { it.toEntity() },
            contributions = contributions.map { it.toEntity() },
        )
    }
}
