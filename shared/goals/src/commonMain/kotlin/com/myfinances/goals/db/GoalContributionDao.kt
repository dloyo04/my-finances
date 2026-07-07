package com.myfinances.goals.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Room data access object for [GoalContributionEntity]. Contributions are append-only. */
@Dao
interface GoalContributionDao {

    @Insert
    suspend fun insert(contribution: GoalContributionEntity)

    @Query("SELECT * FROM goal_contributions WHERE id = :id")
    suspend fun getById(id: String): GoalContributionEntity?

    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId")
    fun getForGoal(goalId: String): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions")
    fun getAll(): Flow<List<GoalContributionEntity>>
}
