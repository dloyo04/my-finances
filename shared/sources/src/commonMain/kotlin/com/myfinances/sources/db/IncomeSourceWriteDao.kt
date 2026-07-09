package com.myfinances.sources.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object providing an atomic full-replace write for [IncomeSourceEntity].
 *
 * [replaceAll] is used only when restoring a backup: it wipes every existing income
 * source and inserts the given ones in a single `@Transaction`, so a failure on any one
 * insert rolls back the whole write (including the wipe).
 *
 * This is a deliberate, narrow exception to the project's soft-delete convention for
 * income sources: it applies ONLY to restoring a backup, never to normal user-facing
 * deletion (income sources are still archived via [IncomeSourceDao], never hard-deleted,
 * everywhere else). A restore replaces the entire local income-source set with the
 * backup's content in one atomic transaction, so there is no partial state left dangling
 * for `archivedAt`-based history to resolve against.
 */
@Dao
abstract class IncomeSourceWriteDao {

    @Query("DELETE FROM income_sources")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insertAll(sources: List<IncomeSourceEntity>)

    @Transaction
    open suspend fun replaceAll(sources: List<IncomeSourceEntity>) {
        deleteAll()
        if (sources.isNotEmpty()) {
            insertAll(sources)
        }
    }
}
