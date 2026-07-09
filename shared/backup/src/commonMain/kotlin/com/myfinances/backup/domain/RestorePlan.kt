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
 * The validated, ready-to-write result of checking a [BackupDocument] bundle: every
 * cross-reference inside the bundle resolves, and every domain object has already been
 * reconstructed (re-running its own `init {}` invariants in the process).
 *
 * The property declaration order below IS the safe restore order — a future
 * `RestoreBackupUseCase` must write these lists to their owning repositories in this
 * exact sequence so a foreign reference is never written before the row it points to:
 * categories, then income sources, then accounts, then ledger entries, then budgets,
 * then recurring templates, then recurring occurrences, then savings goals, then goal
 * contributions.
 */
data class RestorePlan(
    val categories: List<Category>,
    val incomeSources: List<IncomeSource>,
    val accounts: List<Account>,
    val ledgerEntries: List<LedgerEntry>,
    val budgets: List<Budget>,
    val recurringTemplates: List<RecurringTemplate>,
    val recurringOccurrences: List<RecurringOccurrence>,
    val savingsGoals: List<SavingsGoal>,
    val goalContributions: List<GoalContribution>,
)
