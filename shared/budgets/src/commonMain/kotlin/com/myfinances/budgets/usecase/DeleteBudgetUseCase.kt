package com.myfinances.budgets.usecase

import com.myfinances.budgets.repository.BudgetRepository

/**
 * Hard-deletes a budget (see `Budget`'s kdoc for why budgets are hard-deleted rather than
 * archived, unlike most other entities in this project).
 */
class DeleteBudgetUseCase(
    private val budgetRepository: BudgetRepository,
) {

    sealed class Result {
        /** The budget was deleted. */
        data object Deleted : Result()

        /** No budget exists with the given id. */
        data object BudgetNotFound : Result()
    }

    suspend operator fun invoke(budgetId: String): Result {
        budgetRepository.getById(budgetId) ?: return Result.BudgetNotFound
        budgetRepository.delete(budgetId)
        return Result.Deleted
    }
}
