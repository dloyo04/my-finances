package com.myfinances.backup.domain

import com.myfinances.categorization.domain.Category
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.budgets.domain.Budget
import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.sources.domain.IncomeSource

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
)
