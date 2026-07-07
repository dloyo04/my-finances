package com.myfinances.goals.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Room data access object for [SavingsGoalEntity]. */
@Dao
interface SavingsGoalDao {

    @Insert
    suspend fun insert(goal: SavingsGoalEntity)

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getById(id: String): SavingsGoalEntity?

    @Query("SELECT * FROM savings_goals WHERE archived_at IS NULL")
    fun getActive(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    fun getAll(): Flow<List<SavingsGoalEntity>>
}
