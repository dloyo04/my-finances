package com.nomoney.sources.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [SourcesDatabase] instance wired with [openHelperFactory] (SQLCipher)
 * when provided, or [BundledSQLiteDriver] otherwise.
 */
fun createSourcesDatabase(
    context: Context,
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): SourcesDatabase {
    val builder = Room.databaseBuilder<SourcesDatabase>(
        context = context.applicationContext,
        name = "nomoney-sources.db",
    ).setQueryCoroutineContext(Dispatchers.IO)
    return (
        if (openHelperFactory != null) builder.openHelperFactory(openHelperFactory)
        else builder.setDriver(BundledSQLiteDriver())
        ).build()
}
