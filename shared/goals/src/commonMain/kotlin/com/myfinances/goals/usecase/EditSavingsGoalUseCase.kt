package com.myfinances.goals.usecase

import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Edits an existing savings goal's name, target amount/date, or linked account.
 *
 * The same currency guard `CreateSavingsGoalUseCase` applies at creation also applies here:
 * editing a goal into a state where its target currency no longer matches its linked
 * account's currency is rejected, not persisted.
 */
class EditSavingsGoalUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val accountRepository: AccountRepository,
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

        /** [accountId] was given but no account exists with that id. */
        data object LinkedAccountNotFound : Result()

        /** The proposed target amount's currency differs from the linked account's currency. */
        data object LinkedAccountCurrencyMismatch : Result()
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

        if (accountId != null) {
            val account = accountRepository.getById(accountId) ?: return Result.LinkedAccountNotFound
            if (account.currency != targetAmount.currency) return Result.LinkedAccountCurrencyMismatch
        }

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
