package com.myfinances.budgets.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object providing an atomic full-replace write for [BudgetEntity].
 *
 * [replaceAll] is used only when restoring a backup: it wipes every existing budget and
 * inserts the given ones in a single `@Transaction`, so a failure on any one insert rolls
 * back the whole write (including the wipe).
 *
 * This is a deliberate, narrow exception to the project's general persistence
 * conventions for budgets: it applies ONLY to restoring a backup, never to normal
 * user-facing deletion (see [BudgetDao.delete], which stays a single hard-delete-by-id
 * everywhere else, unaffected by this DAO). A restore replaces the entire local budget
 * set with the backup's content in one atomic transaction, so there is no partial state
 * left dangling.
 */
@Dao
abstract class BudgetWriteDao {

    @Query("DELETE FROM budgets")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insertAll(budgets: List<BudgetEntity>)

    @Transaction
    open suspend fun replaceAll(budgets: List<BudgetEntity>) {
        deleteAll()
        if (budgets.isNotEmpty()) {
            insertAll(budgets)
        }
    }
}
