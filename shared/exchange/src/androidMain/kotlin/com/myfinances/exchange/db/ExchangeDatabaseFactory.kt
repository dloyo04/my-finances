package com.myfinances.exchange.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Creates an [ExchangeDatabase] instance wired with [BundledSQLiteDriver] for KMP
 * compatibility.
 *
 * [BundledSQLiteDriver] ships its own SQLite binary, so the database works identically
 * on all Android API levels without relying on the system SQLite version.
 */
fun createExchangeDatabase(context: Context): ExchangeDatabase {
    return Room.databaseBuilder<ExchangeDatabase>(
        context = context.applicationContext,
        name = "myfinances-exchange.db",
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
