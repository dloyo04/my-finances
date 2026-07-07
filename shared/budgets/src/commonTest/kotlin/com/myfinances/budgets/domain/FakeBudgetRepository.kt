package com.myfinances.budgets.domain

import com.myfinances.budgets.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/**
 * In-memory fake of [BudgetRepository] for budgets-module unit tests.
 *
 * [create] mimics the DB-level UNIQUE(categoryId, month) constraint by throwing
 * [DuplicateKeyException] on collision — exercises the same "last-resort guard" path a
 * real Room unique-index violation would take if a create ever raced past
 * [com.myfinances.budgets.usecase.CreateBudgetUseCase]'s app-level pre-check.
 */
class FakeBudgetRepository(
    initialBudgets: List<Budget> = emptyList(),
) : BudgetRepository {

    private val budgets = linkedMapOf<String, Budget>().apply {
        initialBudgets.forEach { put(it.id, it) }
    }

    class DuplicateKeyException : RuntimeException("UNIQUE constraint failed: budgets.category_id, budgets.month")

    override suspend fun create(budget: Budget) {
        val collision = budgets.values.any { it.categoryId == budget.categoryId && it.month == budget.month }
        if (collision) throw DuplicateKeyException()
        budgets[budget.id] = budget
    }

    override suspend fun update(budget: Budget) {
        budgets[budget.id] = budget
    }

    override suspend fun delete(id: String) {
        budgets.remove(id)
    }

    override suspend fun getById(id: String): Budget? = budgets[id]

    override suspend fun getByCategoryAndMonth(categoryId: String, month: LocalDate): Budget? =
        budgets.values.firstOrNull { it.categoryId == categoryId && it.month == month }

    override fun getAll(): Flow<List<Budget>> = flowOf(budgets.values.toList())

    override fun getForMonth(month: LocalDate): Flow<List<Budget>> =
        flowOf(budgets.values.filter { it.month == month })
}
