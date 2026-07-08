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
}
