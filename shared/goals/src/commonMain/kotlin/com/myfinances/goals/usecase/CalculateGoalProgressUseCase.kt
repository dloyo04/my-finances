package com.myfinances.goals.usecase

import com.myfinances.goals.domain.GoalProgress
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyMismatchException
import com.myfinances.money.Money
import kotlinx.coroutines.flow.first

/**
 * Resolves a [SavingsGoal]'s current amount — the manual running sum of contributions, or
 * the linked account's live balance — and returns it as a [GoalProgress].
 *
 * LINKED mode reads `:shared:ledger`'s [AccountRepository]/[LedgerEntryRepository]/
 * [BalanceService] directly rather than maintaining any duplicate balance in this module,
 * per the delta spec's explicit "do not maintain a stale duplicate balance" requirement.
 */
class CalculateGoalProgressUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val goalContributionRepository: GoalContributionRepository,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val balanceService: BalanceService = BalanceService(),
) {

    sealed class Result {
        data class Calculated(val progress: GoalProgress) : Result()
        data object GoalNotFound : Result()

        /** The goal is LINKED but its `accountId` no longer resolves to an account. */
        data object LinkedAccountNotFound : Result()

        /**
         * The goal is LINKED to an account whose currency no longer matches the goal's
         * target currency — a pre-existing inconsistent record `CreateSavingsGoalUseCase`/
         * `EditSavingsGoalUseCase` would now refuse to create, but this call still surfaces
         * it as a UI error state instead of letting `GoalProgress`'s guard crash the caller.
         */
        data object LinkedAccountCurrencyMismatch : Result()
    }

    suspend operator fun invoke(goalId: String): Result {
        val goal = savingsGoalRepository.getById(goalId) ?: return Result.GoalNotFound

        val currentAmount = if (goal.isLinked) {
            val account = accountRepository.getById(goal.accountId!!) ?: return Result.LinkedAccountNotFound
            val entries = ledgerEntryRepository.getAll().first()
            val postings = entries.flatMap { entry ->
                entry.postings.map { PostingWithArchiveFlag(it, entry.archivedAt != null) }
            }
            balanceService.calculateBalance(account, postings)
        } else {
            goalContributionRepository.getForGoal(goalId).first()
                .fold(Money.zero(goal.targetAmount.currency)) { acc, contribution -> acc + contribution.delta }
        }

        return try {
            Result.Calculated(GoalProgress(goal, currentAmount))
        } catch (e: CurrencyMismatchException) {
            Result.LinkedAccountCurrencyMismatch
        }
    }
}
