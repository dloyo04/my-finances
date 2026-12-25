package com.nomoney.budgets.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [BudgetsDatabase] instance wired with [openHelperFactory] (SQLCipher)
 * when provided, or [BundledSQLiteDriver] otherwise.
 */
fun createBudgetsDatabase(
    context: Context,
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): BudgetsDatabase {
    val builder = Room.databaseBuilder<BudgetsDatabase>(
        context = context.applicationContext,
        name = "nomoney-budgets.db",
    ).setQueryCoroutineContext(Dispatchers.IO)
    return (
        if (openHelperFactory != null) builder.openHelperFactory(openHelperFactory)
        else builder.setDriver(BundledSQLiteDriver())
        ).build()
}
