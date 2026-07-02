package com.myfinances.sources.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [SourcesDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createSourcesDatabase(context: Context): SourcesDatabase {
    return Room.databaseBuilder<SourcesDatabase>(
        context = context.applicationContext,
        name = "myfinances-sources.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
