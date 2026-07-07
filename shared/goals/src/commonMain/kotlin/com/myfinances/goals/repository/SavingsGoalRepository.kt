package com.myfinances.goals.repository

import com.myfinances.goals.domain.SavingsGoal
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [SavingsGoal] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomSavingsGoalRepository`) implements it in the data layer.
 */
interface SavingsGoalRepository {

    /** Persists a new savings goal. */
    suspend fun create(goal: SavingsGoal)

    /** Persists changes to an existing savings goal. */
    suspend fun update(goal: SavingsGoal)

    /** Marks the savings goal identified by [id] as archived (soft delete). */
    suspend fun archive(id: String)

    /** Returns the savings goal identified by [id], or null if none exists. */
    suspend fun getById(id: String): SavingsGoal?

    /** Reactive stream of every savings goal that has not been archived. */
    fun getActive(): Flow<List<SavingsGoal>>

    /** Reactive stream of every savings goal, including archived ones. */
    fun getAll(): Flow<List<SavingsGoal>>
}
