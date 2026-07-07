package com.myfinances.budgets.repository

import com.myfinances.budgets.domain.Budget
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Port (interface) for persisting and retrieving [Budget] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomBudgetRepository`) implements it in the data layer.
 */
interface BudgetRepository {

    /**
     * Persists a new budget.
     *
     * The underlying store enforces a UNIQUE(categoryId, month) constraint at the schema
     * level (see `BudgetEntity`'s index). Implementations MUST let a constraint violation
     * propagate rather than silently swallowing it — `CreateBudgetUseCase`'s app-level
     * pre-check is the normal guard; the schema constraint is the last-resort guarantee
     * against a genuine concurrent race.
     */
    suspend fun create(budget: Budget)

    /** Persists changes to an existing budget (limit change). */
    suspend fun update(budget: Budget)

    /** Hard-deletes the budget identified by [id]. No-op if it does not exist. */
    suspend fun delete(id: String)

    /** Returns the budget identified by [id], or null if none exists. */
    suspend fun getById(id: String): Budget?

    /** Returns the budget for [categoryId] in [month], or null if none exists. */
    suspend fun getByCategoryAndMonth(categoryId: String, month: LocalDate): Budget?

    /** Reactive stream of every budget. */
    fun getAll(): Flow<List<Budget>>

    /** Reactive stream of every budget for [month]. */
    fun getForMonth(month: LocalDate): Flow<List<Budget>>
}
