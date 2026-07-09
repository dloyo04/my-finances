package com.myfinances.goals.db

import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.goals.repository.GoalsBackupWriter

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
