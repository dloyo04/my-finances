package com.myfinances.budgets.usecase

import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.repository.BudgetRepository
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Creates a new monthly budget for a category, after validating the limit and checking
 * for an existing budget on the same (categoryId, month) pair.
 *
 * The app-level [BudgetRepository.getByCategoryAndMonth] check below is the primary,
 * user-friendly guard, reported as [Result.DuplicateBudget]. The actual non-negotiable
 * guarantee is the DB-level UNIQUE(category_id, month) index declared on `BudgetEntity`:
 * if two creates for the same key ever raced past this pre-check (this app has no
 * multi-process or multi-device writers in v1, so this is an extremity, not a routine
 * path), the losing [BudgetRepository.create] call throws a platform-specific constraint
 * violation that propagates uncaught — this project has no existing precedent for
 * wrapping DB constraint exceptions into a typed `Result`, so this use case does not
 * invent one speculatively.
 */
class CreateBudgetUseCase(
    private val budgetRepository: BudgetRepository,
) {

    sealed class Result {
        /** The budget was created. */
        data class Created(val budget: Budget) : Result()

        /** A budget already exists for this category+month. */
        data object DuplicateBudget : Result()

        /** The proposed limit is not strictly positive. */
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

        budgetRepository.create(budget)
        return Result.Created(budget)
    }
}
