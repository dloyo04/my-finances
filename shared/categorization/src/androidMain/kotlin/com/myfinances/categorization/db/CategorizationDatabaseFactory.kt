package com.myfinances.categorization.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [CategorizationDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createCategorizationDatabase(context: Context): CategorizationDatabase {
    return Room.databaseBuilder<CategorizationDatabase>(
        context = context.applicationContext,
        name = "myfinances-categorization.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
