package com.myfinances.goals.usecase

import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/** Edits an existing savings goal's name, target amount/date, or linked account. */
class EditSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
) {

    sealed class Result {
        /** The goal was updated. */
        data object Updated : Result()

        /** No goal exists with the given id. */
        data object GoalNotFound : Result()

        /** The proposed name is blank. */
        data object BlankName : Result()

        /** The proposed target amount is not strictly positive. */
        data object InvalidTargetAmount : Result()
    }

    suspend operator fun invoke(
        goalId: String,
        name: String,
        targetAmount: Money,
        targetDate: LocalDate?,
        accountId: String?,
    ): Result {
        val existing = savingsGoalRepository.getById(goalId) ?: return Result.GoalNotFound
        if (name.isBlank()) return Result.BlankName

        val updated = try {
            existing.copy(
                name = name,
                targetAmount = targetAmount,
                targetDate = targetDate,
                accountId = accountId,
            )
        } catch (e: IllegalArgumentException) {
            return Result.InvalidTargetAmount
        }

        savingsGoalRepository.update(updated)
        return Result.Updated
    }
}
