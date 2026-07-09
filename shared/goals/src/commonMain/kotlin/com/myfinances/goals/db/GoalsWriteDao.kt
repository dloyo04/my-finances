package com.myfinances.goals.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Room data access object providing an atomic full-replace write across
 * [SavingsGoalEntity] and [GoalContributionEntity].
 *
 * [replaceAll] is used only when restoring a backup: it wipes every existing goal and
 * contribution and inserts the given ones in a single `@Transaction`, so a failure on any
 * one insert rolls back the whole write (including the wipe). Contributions are deleted
 * before goals, and goals are inserted before contributions, since `goal_id` is an enforced
 * foreign key (`CASCADE`) from contributions to goals.
 *
 * This is a deliberate, narrow exception to the project's soft-delete convention for
 * savings goals: it applies ONLY to restoring a backup, never to normal user-facing
 * deletion (goals are still archived via [SavingsGoalDao], never hard-deleted, everywhere
 * else). A restore replaces the entire local goals data set with the backup's content in
 * one atomic transaction, so there is no partial state left dangling for history to
 * resolve against.
 */
@Dao
abstract class GoalsWriteDao {

    @Query("DELETE FROM goal_contributions")
    abstract suspend fun deleteAllContributions()

    @Query("DELETE FROM savings_goals")
    abstract suspend fun deleteAllGoals()

    @Insert
    abstract suspend fun insertGoals(goals: List<SavingsGoalEntity>)

    @Insert
    abstract suspend fun insertContributions(contributions: List<GoalContributionEntity>)

    @Transaction
    open suspend fun replaceAll(
        goals: List<SavingsGoalEntity>,
        contributions: List<GoalContributionEntity>,
    ) {
        deleteAllContributions()
        deleteAllGoals()
        if (goals.isNotEmpty()) {
            insertGoals(goals)
        }
        if (contributions.isNotEmpty()) {
            insertContributions(contributions)
        }
    }
}
