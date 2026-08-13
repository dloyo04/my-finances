package com.myfinances.goals.usecase

import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.ledger.repository.AccountRepository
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
 *
 * A LINKED goal's [targetAmount] currency must match its account's currency — otherwise
 * `GoalProgress` (built later, when progress is read) would compare amounts across
 * currencies. Refusing the mismatch here, before persistence, is the normal guard; see
 * `GoalProgress`'s `init` for the defensive backstop against a pre-existing bad record.
 */
class CreateSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val accountRepository: AccountRepository,
) {

    sealed class Result {
        /** The goal was created. */
        data class Created(val goal: SavingsGoal) : Result()

        /** The proposed name is blank. */
        data object BlankName : Result()

        /** The proposed target amount is not strictly positive. */
        data object InvalidTargetAmount : Result()

        /** [accountId] was given but no account exists with that id. */
        data object LinkedAccountNotFound : Result()

        /** The proposed target amount's currency differs from the linked account's currency. */
        data object LinkedAccountCurrencyMismatch : Result()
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

        if (accountId != null) {
            val account = accountRepository.getById(accountId) ?: return Result.LinkedAccountNotFound
            if (account.currency != targetAmount.currency) return Result.LinkedAccountCurrencyMismatch
        }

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
