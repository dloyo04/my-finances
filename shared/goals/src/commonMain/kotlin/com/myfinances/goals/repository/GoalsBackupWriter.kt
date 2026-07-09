package com.myfinances.goals.repository

import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * savings goal and contribution before inserting the given ones, as a single atomic write.
 * The given [goals] and [contributions] must carry the exact ids recorded in the backup;
 * [replaceAll] never regenerates or remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's soft-delete convention:
 * it hard-deletes existing goals and contributions rather than archiving them. This is safe
 * ONLY here because a restore is a single atomic transaction that replaces the entire local
 * goals data set with the backup's content — there is no partial state to resolve history
 * against, since the backup itself becomes the complete data set. This port must never be
 * used for ordinary user-facing deletion, which stays soft-delete (archive) everywhere else.
 */
interface GoalsBackupWriter {

    /**
     * Wipes all existing savings goals and contributions and inserts [goals] and
     * [contributions] in their place, atomically. Ids are preserved exactly as given.
     */
    suspend fun replaceAll(goals: List<SavingsGoal>, contributions: List<GoalContribution>)
}
