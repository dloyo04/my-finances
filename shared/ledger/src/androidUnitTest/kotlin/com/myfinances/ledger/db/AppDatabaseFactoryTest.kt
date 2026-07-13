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

/**
 * Exercises the ACTUAL [createAppDatabase] function (not [MigrationTestHelper] in
 * isolation) against a real, on-disk database whose schema version has no matching
 * migration. [createAppDatabase] hardcodes [androidx.sqlite.driver.bundled.BundledSQLiteDriver]
 * for production use, but that driver has no native binary under Robolectric/JVM on
 * Windows, so this test substitutes [AndroidSQLiteDriver] via [createAppDatabase]'s
 * optional `driver` parameter — the same substitution [LedgerDatabaseMigrationTest] and
 * every DAO test in this module already rely on.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDatabaseFactoryTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    // Must match the name createAppDatabase hardcodes internally, so the seeded file below
    // is the exact file createAppDatabase() opens.
    private val dbName = "myfinances.db"

    @get:Rule
    val migrationTestHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = context.getDatabasePath(dbName),
        driver = AndroidSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = {
            Room.databaseBuilder<AppDatabase>(context = context, name = dbName)
                .setDriver(AndroidSQLiteDriver())
                .build()
        },
    )

    @Test
    fun `open failure surfaces as LedgerDatabaseException not raw Room error`() {
        // Seed a real on-disk v1 database, then bump its recorded schema version past
        // anything createAppDatabase's migrations (1->2, 2->3) know how to reach. Room has
        // no migration path defined for this version, so opening it for real must fail.
        val connectionAtV1 = migrationTestHelper.createDatabase(1)
        connectionAtV1.execSQL("PRAGMA user_version = 99")
        connectionAtV1.close()

        assertFailsWith<LedgerDatabaseException> {
            createAppDatabase(context = context, driver = AndroidSQLiteDriver())
        }
    }
}
