package com.myfinances.budgets.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [BudgetsDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility, mirroring `createExchangeDatabase`.
 */
fun createBudgetsDatabase(context: Context): BudgetsDatabase {
    return Room.databaseBuilder<BudgetsDatabase>(
        context = context.applicationContext,
        name = "myfinances-budgets.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
