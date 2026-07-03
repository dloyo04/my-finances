package com.myfinances.recurring.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [RecurringDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createRecurringDatabase(context: Context): RecurringDatabase {
    return Room.databaseBuilder<RecurringDatabase>(
        context = context.applicationContext,
        name = "myfinances-recurring.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
