package com.myfinances.backup.usecase

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** In-memory fake of [BudgetRepository] for backup-module unit tests. */
class FakeBudgetRepository(
    initialBudgets: List<Budget> = emptyList(),
) : BudgetRepository {

    private val budgets = linkedMapOf<String, Budget>().apply {
        initialBudgets.forEach { put(it.id, it) }
    }

    override suspend fun create(budget: Budget) {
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
