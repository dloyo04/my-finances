package com.myfinances.goals.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Room database for the goals module.
 *
 * Separate database from every other module's, keeping this capability's persistence
 * independent. [SavingsGoal] optionally references an `accountId` from `:shared:ledger`,
 * but that reference is a plain string id, never a cross-database foreign key or shared
 * table — linked-mode balance derivation reads `:shared:ledger`'s repositories directly at
 * the use-case layer (see `CalculateGoalProgressUseCase`), not through this database.
 *
 * version = 1: initial schema.
 */
@Database(
    entities = [
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
    ],
    version = 1,
)
@ConstructedBy(GoalsDatabaseConstructor::class)
abstract class GoalsDatabase : RoomDatabase() {
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun goalsWriteDao(): GoalsWriteDao
}

/**
 * Generated companion for [GoalsDatabase]. Room uses this to create the database via the
 * KMP-compatible [BundledSQLiteDriver] path.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object GoalsDatabaseConstructor : RoomDatabaseConstructor<GoalsDatabase> {
    override fun initialize(): GoalsDatabase
}
