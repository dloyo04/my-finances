package com.myfinances.ledger.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * The ledger module's first schema migration: adds the `category_allocation` table for
 * split transactions.
 *
 * This is purely additive — no existing table is altered, so every pre-existing
 * `ledger_entries` row stays valid and untouched. The DDL below matches Room's generated
 * schema for version 2 exactly (see `shared/ledger/schemas/.../2.json`); a mismatch here
 * would make Room reject the database as invalid at startup.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `category_allocation` (
                `id` TEXT NOT NULL,
                `ledger_entry_id` TEXT NOT NULL,
                `category_id` TEXT NOT NULL,
                `amount` TEXT NOT NULL,
                `currency_code` TEXT NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`ledger_entry_id`) REFERENCES `ledger_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_category_allocation_ledger_entry_id` ON `category_allocation` (`ledger_entry_id`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_category_allocation_category_id` ON `category_allocation` (`category_id`)"
        )
    }
}
