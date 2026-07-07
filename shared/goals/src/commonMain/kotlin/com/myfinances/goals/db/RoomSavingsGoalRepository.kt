package com.myfinances.goals.db

import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.goals.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Room-backed adapter for [SavingsGoalRepository], delegating to [SavingsGoalDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to today's date rather than removing the
 * row, so recorded contribution history stays intact after a goal is archived.
 */
class RoomSavingsGoalRepository(
    private val savingsGoalDao: SavingsGoalDao,
) : SavingsGoalRepository {

    override suspend fun create(goal: SavingsGoal) {
        savingsGoalDao.insert(goal.toEntity())
    }

    override suspend fun update(goal: SavingsGoal) {
        savingsGoalDao.update(goal.toEntity())
    }

    override suspend fun archive(id: String) {
        val existing = savingsGoalDao.getById(id) ?: return
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        savingsGoalDao.update(existing.copy(archivedAt = today.toString()))
    }

    override suspend fun getById(id: String): SavingsGoal? =
        savingsGoalDao.getById(id)?.toDomain()

    override fun getActive(): Flow<List<SavingsGoal>> =
        savingsGoalDao.getActive().map { goals -> goals.map { it.toDomain() } }

    override fun getAll(): Flow<List<SavingsGoal>> =
        savingsGoalDao.getAll().map { goals -> goals.map { it.toDomain() } }
}
