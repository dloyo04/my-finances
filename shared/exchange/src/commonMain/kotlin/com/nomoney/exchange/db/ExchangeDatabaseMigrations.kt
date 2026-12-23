package com.nomoney.exchange.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE exchange_rate_quotes ADD COLUMN actual_source_id TEXT")
        connection.execSQL("ALTER TABLE exchange_rate_quotes ADD COLUMN verified_at TEXT")
    }
}
