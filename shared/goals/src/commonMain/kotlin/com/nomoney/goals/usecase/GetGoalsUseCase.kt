package com.nomoney.goals.usecase

import com.nomoney.goals.domain.GoalListItem
import com.nomoney.goals.domain.GoalListProgress
import com.nomoney.goals.domain.GoalProgress
import com.nomoney.goals.domain.GoalState
import com.nomoney.goals.repository.GoalContributionRepository
import com.nomoney.goals.repository.SavingsGoalRepository
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyMismatchException
import com.nomoney.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Lists every savings goal, active, completed or archived, as one flat read model so a
 * screen's segmented toggle can filter client-side instead of issuing three round trips.
 *
 * Loads [LedgerEntryRepository.getAll] exactly once and reuses the resulting posting list
 * across every LINKED goal in the loop — the per-goal `CalculateGoalProgressUseCase`
 * reloads it on every call, which this use case deliberately avoids for a list of goals.
 */
class GetGoalsUseCase(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val goalContributionRepository: GoalContributionRepository,
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val balanceService: BalanceService = BalanceService(),
) {

    suspend operator fun invoke(asOf: LocalDate): List<GoalListItem> {
        val goals = savingsGoalRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        val postingsWithFlag = entries.flatMap { entry ->
            entry.postings.map { PostingWithArchiveFlag(it, entry.archivedAt != null) }
        }

        return goals.map { goal ->
            val linkedAccount = goal.accountId?.let { accountRepository.getById(it) }

            val currentAmount = if (goal.isLinked) {
                linkedAccount?.let { balanceService.calculateBalance(it, postingsWithFlag) }
            } else {
                val contributions = goalContributionRepository.getForGoal(goal.id).first()
                if (contributions.any { it.delta.currency != goal.targetAmount.currency }) null
                else contributions.fold(Money.zero(goal.targetAmount.currency)) { acc, contribution -> acc + contribution.delta }
            }

            val progress = currentAmount?.let {
                try {
                    GoalProgress(goal, it)
                } catch (mismatch: CurrencyMismatchException) {
                    null
                }
            }
            val state = when {
                goal.archivedAt != null -> GoalState.Archived
                progress?.isComplete == true -> GoalState.Completed
                else -> GoalState.Active
            }
            val isOverdue = goal.targetDate != null && goal.targetDate < asOf && progress != null && state != GoalState.Completed

            GoalListItem(
                goalId = goal.id,
                name = goal.name,
                targetAmount = goal.targetAmount,
                progress = progress?.let { GoalListProgress.Available(it.currentAmount, it.percentComplete) }
                    ?: GoalListProgress.Unavailable,
                state = state,
                targetDate = goal.targetDate,
                isOverdue = isOverdue,
                linkedAccountName = linkedAccount?.name,
            )
        }
    }
}
