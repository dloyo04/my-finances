package com.myfinances.goals.usecase

import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Creates a new savings goal.
 *
 * [currentAmount] should be passed as [Money.zero] for a fresh goal — a non-zero starting
 * balance for a MANUAL goal is created via `RecordGoalContributionUseCase`, not baked into
 * `create`, keeping "current amount == sum of contributions" true from goal #1. For a
 * LINKED goal (`accountId` != null), [currentAmount] is ignored entirely at read time (see
 * `SavingsGoal`'s kdoc), so its initial value here is immaterial.
 */
class CreateSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
) {

    sealed class Result {
        /** The goal was created. */
        data class Created(val goal: SavingsGoal) : Result()

        /** The proposed name is blank. */
        data object BlankName : Result()

        /** The proposed target amount is not strictly positive. */
        data object InvalidTargetAmount : Result()
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        targetAmount: Money,
        currentAmount: Money,
        targetDate: LocalDate? = null,
        accountId: String? = null,
    ): Result {
        if (name.isBlank()) return Result.BlankName

        val goal = try {
            SavingsGoal(
                id = id,
                name = name,
                targetAmount = targetAmount,
                currentAmount = currentAmount,
                targetDate = targetDate,
                accountId = accountId,
            )
        } catch (e: IllegalArgumentException) {
            return Result.InvalidTargetAmount
        }

        savingsGoalRepository.create(goal)
        return Result.Created(goal)
    }
}
