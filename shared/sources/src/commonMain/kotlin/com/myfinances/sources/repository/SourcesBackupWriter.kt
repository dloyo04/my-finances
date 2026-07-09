package com.myfinances.sources.repository

import com.myfinances.sources.domain.IncomeSource

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * income source before inserting the given ones, as a single atomic write. The given
 * [sources] must carry the exact ids recorded in the backup; [replaceAll] never
 * regenerates or remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's soft-delete convention:
 * it hard-deletes existing income sources rather than archiving them. This is safe ONLY
 * here because a restore is a single atomic transaction that replaces the entire local
 * income-source set with the backup's content — there is no partial state to resolve
 * history against, since the backup itself becomes the complete data set. This port must
 * never be used for ordinary user-facing deletion, which stays soft-delete everywhere else.
 */
interface SourcesBackupWriter {

    /**
     * Wipes all existing income sources and inserts [sources] in their place, atomically.
     * Ids are preserved exactly as given; archived sources are restored with their
     * original `archivedAt` value intact.
     */
    suspend fun replaceAll(sources: List<IncomeSource>)
}
