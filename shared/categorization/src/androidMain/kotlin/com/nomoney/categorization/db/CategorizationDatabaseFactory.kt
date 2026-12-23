package com.nomoney.categorization.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates a [CategorizationDatabase] instance wired with [openHelperFactory] (SQLCipher)
 * when provided, or [BundledSQLiteDriver] otherwise.
 */
fun createCategorizationDatabase(
    context: Context,
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): CategorizationDatabase {
    val builder = Room.databaseBuilder<CategorizationDatabase>(
        context = context.applicationContext,
        name = "nomoney-categorization.db",
    ).setQueryCoroutineContext(Dispatchers.IO)
    return (
        if (openHelperFactory != null) builder.openHelperFactory(openHelperFactory)
        else builder.setDriver(BundledSQLiteDriver())
        ).build()
}
