package com.myfinances.goals.repository

import com.myfinances.goals.domain.GoalContribution
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [GoalContribution] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomGoalContributionRepository`) implements it in the data layer.
 */
interface GoalContributionRepository {

    /** Persists a new contribution. Contributions are append-only — never updated or deleted in v1. */
    suspend fun create(contribution: GoalContribution)

    /** Returns the contribution identified by [id], or null if none exists. */
    suspend fun getById(id: String): GoalContribution?

    /** Reactive stream of every contribution recorded for [goalId]. */
    fun getForGoal(goalId: String): Flow<List<GoalContribution>>

    /** Reactive stream of every contribution across all goals. */
    fun getAll(): Flow<List<GoalContribution>>
}
