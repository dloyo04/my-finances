package com.myfinances.ledger.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Verifies the project's first Room migration: version 1 (no `category_allocation` table)
 * to version 2 (adds it). This is purely additive, so pre-existing rows must survive the
 * migration completely untouched.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LedgerDatabaseMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val testDbName = "ledger-migration-test.db"
    private val failureTestDbName = "ledger-migration-failure-test.db"

    @get:Rule
    val migrationTestHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = context.getDatabasePath(testDbName),
        driver = AndroidSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = {
            Room.databaseBuilder<AppDatabase>(context = context, name = testDbName)
                .setDriver(AndroidSQLiteDriver())
                .build()
        },
    )

    // Separate Rule/db file so the missing-migration failure test (below) always starts
    // from a clean v1 database, independent of what [migrationTestHelper] above has already
    // advanced its own db file to in other test methods.
    @get:Rule
    val failureMigrationTestHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = context.getDatabasePath(failureTestDbName),
        driver = AndroidSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = {
            Room.databaseBuilder<AppDatabase>(context = context, name = failureTestDbName)
                .setDriver(AndroidSQLiteDriver())
                .build()
        },
    )

    @Test
    fun `migration from 1 to 2 adds category_allocation table and its indices`() {
        val connectionAtV1 = migrationTestHelper.createDatabase(1)
        connectionAtV1.execSQL(
            """
            INSERT INTO ledger_entries (
                id, entry_type, occurred_at, recorded_at, payee, note, category_id,
                income_source_id, v2_external_id, reconciliation_status, source_of_entry,
                recurring_occurrence_id, archived_at
            ) VALUES (
                'entry-1', 'EXPENSE', 1700000000000, 1700000000000, NULL, NULL, 'cat-food',
                NULL, NULL, 'UNRECONCILED', 'MANUAL', NULL, NULL
            )
            """.trimIndent()
        )
        connectionAtV1.close()

        val connectionAtV2 = migrationTestHelper.runMigrationsAndValidate(2, listOf(MIGRATION_1_2))

        val tableNames = mutableListOf<String>()
        val cursor = connectionAtV2.prepare("SELECT name FROM sqlite_master WHERE type = 'table'")
        while (cursor.step()) {
            tableNames.add(cursor.getText(0))
        }
        cursor.close()
        assertTrue("category_allocation" in tableNames, "Expected category_allocation table to exist after migration")

        val indexNames = mutableListOf<String>()
        val indexCursor = connectionAtV2.prepare("SELECT name FROM sqlite_master WHERE type = 'index'")
        while (indexCursor.step()) {
            indexNames.add(indexCursor.getText(0))
        }
        indexCursor.close()
        assertTrue("index_category_allocation_ledger_entry_id" in indexNames)
        assertTrue("index_category_allocation_category_id" in indexNames)

        val entryCursor = connectionAtV2.prepare("SELECT id, category_id FROM ledger_entries WHERE id = 'entry-1'")
        assertTrue(entryCursor.step(), "Pre-existing ledger_entries row must survive the migration untouched")
        assertTrue(entryCursor.getText(1) == "cat-food")
        entryCursor.close()

        connectionAtV2.close()
    }

    @Test
    fun `migration from 2 to 3 adds tags, debt and balance-alert columns with correct defaults`() {
        val connectionAtV1 = migrationTestHelper.createDatabase(1)
        connectionAtV1.execSQL(
            """
            INSERT INTO ledger_entries (
                id, entry_type, occurred_at, recorded_at, payee, note, category_id,
                income_source_id, v2_external_id, reconciliation_status, source_of_entry,
                recurring_occurrence_id, archived_at
            ) VALUES (
                'entry-1', 'EXPENSE', 1700000000000, 1700000000000, NULL, NULL, 'cat-food',
                NULL, NULL, 'UNRECONCILED', 'MANUAL', NULL, NULL
            )
            """.trimIndent()
        )
        connectionAtV1.execSQL(
            """
            INSERT INTO accounts (
                id, name, account_type, currency_code, opening_balance_amount,
                opening_balance_currency_code, opening_date, archived_at,
                v2_bank_institution_id, v2_bank_account_id
            ) VALUES (
                'account-1', 'Checking', 'CHECKING', 'USD', '100.00',
                'USD', '2024-01-01', NULL, NULL, NULL
            )
            """.trimIndent()
        )
        connectionAtV1.close()

        val connectionAtV3 = migrationTestHelper.runMigrationsAndValidate(
            3,
            listOf(MIGRATION_1_2, MIGRATION_2_3),
        )

        val entryCursor = connectionAtV3.prepare(
            "SELECT tags, debt_direction, debt_counterparty_name, debt_status, debt_settled_at " +
                "FROM ledger_entries WHERE id = 'entry-1'"
        )
        assertTrue(entryCursor.step(), "Pre-existing ledger_entries row must survive the migration")
        assertTrue(entryCursor.getText(0) == "[]", "tags must default to an empty JSON array")
        assertTrue(entryCursor.isNull(1), "debt_direction must default to null")
        assertTrue(entryCursor.isNull(2), "debt_counterparty_name must default to null")
        assertTrue(entryCursor.isNull(3), "debt_status must default to null")
        assertTrue(entryCursor.isNull(4), "debt_settled_at must default to null")
        entryCursor.close()

        val accountCursor = connectionAtV3.prepare(
            "SELECT minimum_balance_amount, minimum_balance_currency_code, alert_enabled, " +
                "warning_threshold_ratio FROM accounts WHERE id = 'account-1'"
        )
        assertTrue(accountCursor.step(), "Pre-existing accounts row must survive the migration")
        assertTrue(accountCursor.isNull(0), "minimum_balance_amount must default to null")
        assertTrue(accountCursor.isNull(1), "minimum_balance_currency_code must default to null")
        assertTrue(accountCursor.getLong(2) == 0L, "alert_enabled must default to false (0)")
        assertTrue(accountCursor.getDouble(3) == 1.2, "warning_threshold_ratio must default to 1.2")
        accountCursor.close()

        connectionAtV3.close()
    }

    /**
     * Pins the failure behavior for a missing/invalid migration path: Room MUST refuse to
     * open a database whose on-disk schema doesn't match the target version and no
     * migration was supplied to bridge the gap, rather than silently discarding data (which
     * is exactly what `fallbackToDestructiveMigration()` would do — deliberately not used,
     * see [createAppDatabase]/[LedgerDatabaseException]). [MigrationTestHelper] validates
     * this the same way Room's real `build()` + first-access path does.
     */
    @Test
    fun `missing migration path throws instead of discarding data`() {
        // NOTE: keep this test method's name short — Robolectric embeds the full method
        // name into its per-test temp data dir path, and a long name here pushed the
        // resulting SQLite db file path past Windows' MAX_PATH, causing a misleading
        // "doesn't exist, check directory permissions" open failure unrelated to this test.
        val connectionAtV1 = failureMigrationTestHelper.createDatabase(1)
        connectionAtV1.close()

        // The exact exception type is Room/SQLite-implementation-defined (observed as
        // IllegalStateException or a SQLite open exception depending on the test driver) —
        // what is pinned here is that opening MUST throw rather than silently succeed with
        // a wrong/destroyed schema.
        assertFailsWith<Exception> {
            // Deliberately omit MIGRATION_2_3 (and MIGRATION_1_2) — Room has no path from
            // v1 to v3 and must fail loudly instead of guessing or wiping the database.
            failureMigrationTestHelper.runMigrationsAndValidate(3, emptyList())
        }
    }
}
