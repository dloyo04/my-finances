package com.myfinances.goals.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [GoalsDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility, mirroring `createExchangeDatabase`.
 */
fun createGoalsDatabase(context: Context): GoalsDatabase {
    return Room.databaseBuilder<GoalsDatabase>(
        context = context.applicationContext,
        name = "myfinances-goals.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
