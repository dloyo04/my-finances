package com.myfinances.ledger.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates an [AppDatabase] instance wired with [BundledSQLiteDriver] for KMP compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createAppDatabase(context: Context): AppDatabase {
    return Room.databaseBuilder<AppDatabase>(
        context = context.applicationContext,
        name = "myfinances.db",
    )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
