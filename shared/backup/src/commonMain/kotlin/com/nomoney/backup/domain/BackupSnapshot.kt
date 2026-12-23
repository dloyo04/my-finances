package com.nomoney.backup.domain

import com.nomoney.categorization.domain.Category
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.repository.StoredDebtCommitment
import com.nomoney.budgets.domain.Budget
import com.nomoney.recurring.domain.RecurringOccurrence
import com.nomoney.recurring.domain.RecurringTemplate
import com.nomoney.sources.domain.IncomeSource

/**
 * A point-in-time snapshot of every in-scope domain object, gathered from all six
 * capability modules a backup covers. This is the single input `BackupExportService`
 * needs to build a `BackupDocument` — the caller (a future repository/use case) is
 * responsible for reading each list from its owning module's repository, including
 * archived rows, before assembling this snapshot.
 */
data class BackupSnapshot(
    val accounts: List<Account>,
    val ledgerEntries: List<LedgerEntry>,
    val categories: List<Category>,
    val incomeSources: List<IncomeSource>,
    val recurringTemplates: List<RecurringTemplate>,
    val recurringOccurrences: List<RecurringOccurrence>,
    val budgets: List<Budget>,
    val savingsGoals: List<SavingsGoal>,
    val goalContributions: List<GoalContribution>,
    val profiles: List<Profile> = emptyList(),
    val debtCommitments: List<StoredDebtCommitment> = emptyList(),
    val debtMovements: List<DebtMovement> = emptyList(),
)
