package com.myfinances.budgets.repository

import com.myfinances.budgets.domain.Budget

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * budget before inserting the given ones, as a single atomic write. The given [budgets]
 * must carry the exact ids recorded in the backup; [replaceAll] never regenerates or
 * remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's general persistence
 * conventions: it hard-deletes existing budgets rather than deleting them one by one
 * via [BudgetRepository.delete]. This is safe ONLY here because a restore is a single
 * atomic transaction that replaces the entire local budget set with the backup's
 * content — there is no partial state to resolve against, since the backup itself
 * becomes the complete data set. This port must never be used for ordinary user-facing
 * deletion.
 */
interface BudgetsBackupWriter {

    /**
     * Wipes all existing budgets and inserts [budgets] in their place, atomically.
     * Ids are preserved exactly as given.
     */
    suspend fun replaceAll(budgets: List<Budget>)
}
