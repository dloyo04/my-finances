package com.myfinances.goals.usecase

import com.myfinances.goals.repository.SavingsGoalRepository

/** Archives (soft-deletes) a savings goal. Its contribution history is preserved. */
class ArchiveSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
) {

    sealed class Result {
        /** The goal was archived. */
        data object Archived : Result()

        /** No goal exists with the given id. */
        data object GoalNotFound : Result()
    }

    suspend operator fun invoke(goalId: String): Result {
        savingsGoalRepository.getById(goalId) ?: return Result.GoalNotFound
        savingsGoalRepository.archive(goalId)
        return Result.Archived
    }
}
