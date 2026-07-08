package com.myfinances.budgets.usecase

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Creates a new monthly budget for a category, after validating the limit and checking
 * for an existing budget on the same (categoryId, month) pair.
 */
class CreateBudgetUseCase(
    private val budgetRepository: BudgetRepository,
) {

    sealed class Result {
        /** The budget was created. */
        data class Created(val budget: Budget) : Result()

        /** A budget already exists for this category+month. */
        data object DuplicateBudget : Result()

        /** The proposed limit is negative. */
        data object InvalidLimit : Result()
    }

    suspend operator fun invoke(
        id: String,
        categoryId: String,
        month: LocalDate,
        limit: Money,
    ): Result {
        if (budgetRepository.getByCategoryAndMonth(categoryId, month) != null) {
            return Result.DuplicateBudget
        }

        val budget = try {
            Budget(id = id, categoryId = categoryId, month = month, limit = limit)
        } catch (e: IllegalArgumentException) {
            return Result.InvalidLimit
        }

        // DB UNIQUE(category_id, month) is the real guard; the pre-check above is UX only, not a race-safety net.
        budgetRepository.create(budget)
        return Result.Created(budget)
    }
}
