package com.nomoney.goals.usecase

import com.nomoney.goals.domain.GoalProgress
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyMismatchException
import com.nomoney.money.Money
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
        data object ContributionCurrencyMismatch : Result()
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
            val contributions = goalContributionRepository.getForGoal(goalId).first()
            if (contributions.any { it.delta.currency != goal.targetAmount.currency }) return Result.ContributionCurrencyMismatch
            contributions.fold(Money.zero(goal.targetAmount.currency)) { acc, contribution -> acc + contribution.delta }
        }

        return try {
            Result.Calculated(GoalProgress(goal, currentAmount))
        } catch (e: CurrencyMismatchException) {
            Result.LinkedAccountCurrencyMismatch
        }
    }
}
