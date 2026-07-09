package com.myfinances.budgets.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Room database for the budgets module.
 *
 * Separate database from every other module's, keeping this capability's persistence
 * independent — budgets only depend on `:shared:categorization` (a `categoryId` reference)
 * and `:shared:money` conceptually, never sharing a database or table with ledger,
 * categorization, or reporting.
 *
 * version = 1: initial schema.
 */
@Database(
    entities = [
        BudgetEntity::class,
    ],
    version = 1,
)
@ConstructedBy(BudgetsDatabaseConstructor::class)
abstract class BudgetsDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDao
    abstract fun budgetWriteDao(): BudgetWriteDao
}

/**
 * Generated companion for [BudgetsDatabase]. Room uses this to create the database via
 * the KMP-compatible [BundledSQLiteDriver] path.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object BudgetsDatabaseConstructor : RoomDatabaseConstructor<BudgetsDatabase> {
    override fun initialize(): BudgetsDatabase
}
