package com.myfinances.categorization.repository

import com.myfinances.categorization.domain.Category

/**
 * Port (interface) for restoring this module's data from a backup.
 *
 * Restore is always a full replace (never a merge): [replaceAll] wipes every existing
 * category before inserting the given ones, as a single atomic write. The given
 * [categories] must carry the exact ids recorded in the backup; [replaceAll] never
 * regenerates or remaps an id.
 *
 * [replaceAll] is a deliberate, narrow exception to the project's soft-delete convention:
 * it hard-deletes existing categories rather than archiving them. This is safe ONLY here
 * because a restore is a single atomic transaction that replaces the entire local category
 * tree with the backup's content — there is no partial state to resolve history against,
 * since the backup itself becomes the complete data set. This port must never be used for
 * ordinary user-facing deletion, which stays soft-delete everywhere else.
 */
interface CategorizationBackupWriter {

    /**
     * Wipes all existing categories and inserts [categories] in their place, atomically.
     * Ids are preserved exactly as given; archived categories are restored with their
     * original `archivedAt` value intact.
     */
    suspend fun replaceAll(categories: List<Category>)
}
