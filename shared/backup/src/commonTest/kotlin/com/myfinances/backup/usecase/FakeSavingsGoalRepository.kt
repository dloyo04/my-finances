package com.myfinances.backup.usecase

import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.goals.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** In-memory fake of [SavingsGoalRepository] for backup-module unit tests. */
class FakeSavingsGoalRepository(
    initialGoals: List<SavingsGoal> = emptyList(),
) : SavingsGoalRepository {

    private val goals = linkedMapOf<String, SavingsGoal>().apply {
        initialGoals.forEach { put(it.id, it) }
    }

    override suspend fun create(goal: SavingsGoal) {
        goals[goal.id] = goal
    }

    override suspend fun update(goal: SavingsGoal) {
        goals[goal.id] = goal
    }

    override suspend fun archive(id: String) {
        val existing = goals[id] ?: return
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        goals[id] = existing.copy(archivedAt = today)
    }

    override suspend fun getById(id: String): SavingsGoal? = goals[id]

    override fun getActive(): Flow<List<SavingsGoal>> =
        flowOf(goals.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<SavingsGoal>> = flowOf(goals.values.toList())
}
