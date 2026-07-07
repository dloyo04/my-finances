package com.myfinances.budgets.usecase

import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.money.Money

/**
 * Edits an existing budget's limit. `categoryId` and `month` are immutable once created —
 * changing either is modeled as delete + create, since they form the unique key.
 */
class EditBudgetUseCase(
    private val budgetRepository: BudgetRepository,
) {

    sealed class Result {
        /** The budget's limit was updated. */
        data object Updated : Result()

        /** No budget exists with the given id. */
        data object BudgetNotFound : Result()

        /** The proposed limit is not strictly positive. */
        data object InvalidLimit : Result()
    }

    suspend operator fun invoke(
        budgetId: String,
        newLimit: Money,
    ): Result {
        val existing = budgetRepository.getById(budgetId) ?: return Result.BudgetNotFound

        val updated = try {
            existing.copy(limit = newLimit)
        } catch (e: IllegalArgumentException) {
            return Result.InvalidLimit
        }

        budgetRepository.update(updated)
        return Result.Updated
    }
}
