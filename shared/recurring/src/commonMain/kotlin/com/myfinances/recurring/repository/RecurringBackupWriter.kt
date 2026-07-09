package com.myfinances.recurring.repository

import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringTemplate

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * recurring template and occurrence before inserting the given ones, as a single atomic
 * write. The given [templates] and [occurrences] must carry the exact ids recorded in the
 * backup; [replaceAll] never regenerates or remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's soft-delete convention:
 * it hard-deletes existing templates and occurrences rather than archiving/cancelling them.
 * This is safe ONLY here because a restore is a single atomic transaction that replaces the
 * entire local recurring data set with the backup's content — there is no partial state to
 * resolve history against, since the backup itself becomes the complete data set. This port
 * must never be used for ordinary user-facing deletion, which stays soft-delete everywhere
 * else.
 */
interface RecurringBackupWriter {

    /**
     * Wipes all existing recurring templates and occurrences and inserts [templates] and
     * [occurrences] in their place, atomically. Ids are preserved exactly as given.
     */
    suspend fun replaceAll(templates: List<RecurringTemplate>, occurrences: List<RecurringOccurrence>)
}
