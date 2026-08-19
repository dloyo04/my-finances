package com.myfinances.goals.usecase

import com.myfinances.goals.domain.GoalListItem
import com.myfinances.goals.domain.GoalProgress
import com.myfinances.goals.domain.GoalState
import com.myfinances.goals.repository.GoalContributionRepository
import com.myfinances.goals.repository.SavingsGoalRepository
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyMismatchException
import com.myfinances.money.Money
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
                    ?: Money.zero(goal.targetAmount.currency)
            } else {
                goalContributionRepository.getForGoal(goal.id).first()
                    .fold(Money.zero(goal.targetAmount.currency)) { acc, contribution -> acc + contribution.delta }
            }

            // A goal linked to an account whose currency was changed after the fact can no
            // longer be measured against its target. That is one unreadable row, not a
            // reason for every other goal to disappear, so it degrades to a null percentage
            // instead of propagating out of the whole list read.
            val progress = try {
                GoalProgress(goal, currentAmount)
            } catch (mismatch: CurrencyMismatchException) {
                null
            }
            val state = when {
                goal.archivedAt != null -> GoalState.Archived
                progress?.isComplete == true -> GoalState.Completed
                else -> GoalState.Active
            }
            val isOverdue = goal.targetDate != null && goal.targetDate < asOf && state != GoalState.Completed

            GoalListItem(
                goalId = goal.id,
                name = goal.name,
                targetAmount = goal.targetAmount,
                currentAmount = currentAmount,
                percentComplete = progress?.percentComplete,
                state = state,
                targetDate = goal.targetDate,
                isOverdue = isOverdue,
                linkedAccountName = linkedAccount?.name,
            )
        }
    }
}
