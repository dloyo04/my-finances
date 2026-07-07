package com.myfinances.budgets.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [BudgetEntity].
 *
 * [insert] declares no `onConflict` strategy (defaults to `ABORT`), so inserting a row that
 * collides with the unique (category_id, month) index throws a `SQLiteConstraintException`
 * instead of silently replacing or duplicating — this is the DB-level race guard the v1.1
 * delta spec requires.
 */
@Dao
interface BudgetDao {

    @Insert
    suspend fun insert(budget: BudgetEntity)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun getById(id: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE category_id = :categoryId AND month = :month")
    suspend fun getByCategoryAndMonth(categoryId: String, month: String): BudgetEntity?

    @Query("SELECT * FROM budgets")
    fun getAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE month = :month")
    fun getForMonth(month: String): Flow<List<BudgetEntity>>
}
