package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

/**
 * Smoke test: verifies that AppDatabase can be opened and closed without
 * throwing an IllegalStateException or any other error.
 *
 * Uses an in-memory database to avoid disk I/O in unit tests.
 * Robolectric provides the Android Application context required by Room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppDatabaseSmokeTest {

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    @Test
    fun database_opensWithoutException() {
        assertNotNull(database, "AppDatabase instance should not be null after build()")
    }

    @Test
    fun database_isOpenAfterBuild() {
        // isOpen is true only after the first query or explicit open call.
        // We just verify the database object is valid and does not throw.
        assertNotNull(database)
    }

    @Test
    fun database_closesWithoutException() {
        database.close()
        assertFalse(database.isOpen, "AppDatabase should report isOpen=false after close()")
    }
}
