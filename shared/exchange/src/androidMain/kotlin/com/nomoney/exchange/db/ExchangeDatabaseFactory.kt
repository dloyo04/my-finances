package com.nomoney.exchange.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates an [ExchangeDatabase] instance wired with [openHelperFactory] (SQLCipher)
 * when provided, or [BundledSQLiteDriver] otherwise.
 */
fun createExchangeDatabase(
    context: Context,
    openHelperFactory: SupportSQLiteOpenHelper.Factory? = null,
): ExchangeDatabase {
    val builder = Room.databaseBuilder<ExchangeDatabase>(
        context = context.applicationContext,
        name = "nomoney-exchange.db",
    ).addMigrations(MIGRATION_1_2)
        .setQueryCoroutineContext(Dispatchers.IO)
    return (
        if (openHelperFactory != null) builder.openHelperFactory(openHelperFactory)
        else builder.setDriver(BundledSQLiteDriver())
        ).build()
}
