package com.nomoney.ledger.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.nomoney.ledger.domain.Account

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

/**
 * Adds the tags/debt columns to `ledger_entries` and the balance-alert columns to
 * `accounts`. Purely additive `ALTER TABLE ... ADD COLUMN` statements — no existing table
 * or row is altered otherwise.
 *
 * Every NOT NULL column here has a `DEFAULT` clause matching the `@ColumnInfo(defaultValue
 * = ...)` on the corresponding entity field exactly, so Room's generated schema DDL for
 * version 3 (see `shared/ledger/schemas/.../3.json`) matches this migration's resulting
 * schema — a mismatch would make Room reject the database as invalid at startup.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN tags TEXT NOT NULL DEFAULT '[]'")
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN debt_direction TEXT")
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN debt_counterparty_name TEXT")
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN debt_status TEXT")
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN debt_settled_at INTEGER")
        connection.execSQL("ALTER TABLE accounts ADD COLUMN minimum_balance_amount TEXT")
        connection.execSQL("ALTER TABLE accounts ADD COLUMN minimum_balance_currency_code TEXT")
        connection.execSQL("ALTER TABLE accounts ADD COLUMN alert_enabled INTEGER NOT NULL DEFAULT 0")
        connection.execSQL(
            "ALTER TABLE accounts ADD COLUMN warning_threshold_ratio REAL NOT NULL DEFAULT " +
                Account.DEFAULT_WARNING_THRESHOLD_RATIO_SQL
        )
    }
}

/**
 * Adds the `profiles` table (workspaces) and `accounts.profile_id` column, seeding the
 * default `Personal` profile so every pre-existing account migrates cleanly with zero data loss.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `profiles` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `icon` TEXT,
                `default_currency` TEXT NOT NULL DEFAULT 'USD',
                `is_archived` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        connection.execSQL(
            "INSERT OR IGNORE INTO `profiles` (`id`, `name`, `icon`, `default_currency`, `is_archived`) " +
                "VALUES ('profile-personal', 'Personal', NULL, 'USD', 0)"
        )
        connection.execSQL(
            "ALTER TABLE accounts ADD COLUMN profile_id TEXT NOT NULL DEFAULT 'profile-personal'"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `debt_commitments` (`id` TEXT NOT NULL, `profile_id` TEXT NOT NULL, `direction` TEXT NOT NULL, `counterparty_name` TEXT NOT NULL, `promised_amount` TEXT NOT NULL, `currency_code` TEXT NOT NULL, `revision` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`profile_id`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_commitments_profile_id` ON `debt_commitments` (`profile_id`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `debt_movements` (`id` TEXT NOT NULL, `commitment_id` TEXT NOT NULL, `ledger_entry_id` TEXT NOT NULL, `kind` TEXT NOT NULL, `actual_amount` TEXT NOT NULL, `actual_currency` TEXT NOT NULL, `commitment_amount` TEXT NOT NULL, `commitment_currency` TEXT NOT NULL, `rate_base_currency` TEXT, `rate_quote_currency` TEXT, `confirmed_rate` TEXT, `revision` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`commitment_id`) REFERENCES `debt_commitments`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`ledger_entry_id`) REFERENCES `ledger_entries`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_movements_commitment_id` ON `debt_movements` (`commitment_id`)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_debt_movements_ledger_entry_id` ON `debt_movements` (`ledger_entry_id`)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE accounts ADD COLUMN display_currency_code TEXT")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE debt_commitments ADD COLUMN archived_at INTEGER")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN debt_info_known INTEGER NOT NULL DEFAULT 1")
        connection.execSQL("ALTER TABLE ledger_entries ADD COLUMN tags_known INTEGER NOT NULL DEFAULT 1")
        connection.execSQL(
            "UPDATE ledger_entries SET debt_info_known = CASE WHEN debt_direction IS NULL " +
                "AND debt_counterparty_name IS NULL AND debt_status IS NULL AND debt_settled_at IS NULL " +
                "THEN 0 ELSE 1 END, tags_known = CASE WHEN " +
                "replace(replace(replace(replace(tags, ' ', ''), char(9), ''), char(10), ''), char(13), '') = '[]' " +
                "THEN 0 ELSE 1 END"
        )
    }
}
