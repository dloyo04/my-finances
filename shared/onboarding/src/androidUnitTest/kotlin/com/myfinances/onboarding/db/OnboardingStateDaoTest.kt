package com.myfinances.onboarding.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [OnboardingStateDao] against an in-memory Room database.
 *
 * Covers the singleton-row upsert round trip: no row until the first write, and every
 * subsequent write overwrites the same row (id = 0) rather than creating a new one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingStateDaoTest {

    private lateinit var database: OnboardingDatabase
    private lateinit var dao: OnboardingStateDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = OnboardingDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        dao = database.onboardingStateDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    @Test
    fun `get returns null when no state has been written yet`() = runTest {
        assertNull(dao.get())
    }

    @Test
    fun `upsert then get returns the persisted state`() = runTest {
        dao.upsert(OnboardingStateEntity(baseCurrency = "USD", firstRunComplete = false))

        val loaded = dao.get()

        assertEquals("USD", loaded?.baseCurrency)
        assertEquals(false, loaded?.firstRunComplete)
    }

    @Test
    fun `re-upsert overwrites the singleton row instead of duplicating it`() = runTest {
        dao.upsert(OnboardingStateEntity(baseCurrency = "USD", firstRunComplete = false))
        dao.upsert(OnboardingStateEntity(baseCurrency = "EUR", firstRunComplete = true))

        val loaded = dao.get()

        assertEquals("EUR", loaded?.baseCurrency)
        assertTrue(loaded!!.firstRunComplete)
    }

    @Test
    fun `persistBaseCurrency keeps prior completion flag`() = runTest {
        dao.markSetupComplete()

        dao.persistBaseCurrency("EUR")

        val loaded = dao.get()
        assertEquals("EUR", loaded?.baseCurrency)
        assertTrue(loaded!!.firstRunComplete)
    }

    @Test
    fun `markSetupComplete keeps prior base currency`() = runTest {
        dao.persistBaseCurrency("VES")

        dao.markSetupComplete()

        val loaded = dao.get()
        assertEquals("VES", loaded?.baseCurrency)
        assertTrue(loaded!!.firstRunComplete)
    }
}
