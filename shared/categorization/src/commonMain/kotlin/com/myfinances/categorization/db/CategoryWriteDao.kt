package com.myfinances.categorization.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object providing an atomic full-replace write for [CategoryEntity].
 *
 * [replaceAll] is used only when restoring a backup: it wipes every existing category and
 * inserts the given ones in a single `@Transaction`, so a failure on any one insert rolls
 * back the whole write (including the wipe).
 *
 * This is a deliberate, narrow exception to the project's soft-delete convention for
 * categories: it applies ONLY to restoring a backup, never to normal user-facing deletion
 * (categories are still archived via [CategoryDao], never hard-deleted, everywhere else).
 * A restore replaces the entire local category tree with the backup's content in one
 * atomic transaction, so there is no partial state left dangling for `archivedAt`-based
 * history to resolve against.
 */
@Dao
abstract class CategoryWriteDao {

    @Query("DELETE FROM categories")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insertAll(categories: List<CategoryEntity>)

    @Transaction
    open suspend fun replaceAll(categories: List<CategoryEntity>) {
        deleteAll()
        if (categories.isNotEmpty()) {
            insertAll(categories)
        }
    }
}
