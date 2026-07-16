package com.myfinances.onboarding.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RoomOnboardingStateRepository] against an in-memory Room database.
 *
 * Covers the read-modify-upsert contract: persisting the base currency must not clear an
 * already-set completion flag, and marking setup complete must not clear an already-persisted
 * base currency.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomOnboardingStateRepositoryTest {

    private lateinit var database: OnboardingDatabase
    private lateinit var repository: RoomOnboardingStateRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = OnboardingDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomOnboardingStateRepository(database.onboardingStateDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    @Test
    fun `getBaseCurrency returns null when nothing has been persisted`() = runTest {
        assertNull(repository.getBaseCurrency())
    }

    @Test
    fun `isSetupComplete returns false when nothing has been persisted`() = runTest {
        assertFalse(repository.isSetupComplete())
    }

    @Test
    fun `persistBaseCurrency then getBaseCurrency round-trips the value`() = runTest {
        repository.persistBaseCurrency(CurrencyCode("EUR"))

        assertEquals(CurrencyCode("EUR"), repository.getBaseCurrency())
    }

    @Test
    fun `persistBaseCurrency does not clear an already-complete flag`() = runTest {
        repository.persistBaseCurrency(CurrencyCode("USD"))
        repository.markSetupComplete()

        repository.persistBaseCurrency(CurrencyCode("EUR"))

        assertEquals(CurrencyCode("EUR"), repository.getBaseCurrency())
        assertTrue(repository.isSetupComplete())
    }

    @Test
    fun `markSetupComplete does not clear an already-persisted base currency`() = runTest {
        repository.persistBaseCurrency(CurrencyCode("VES"))

        repository.markSetupComplete()

        assertEquals(CurrencyCode("VES"), repository.getBaseCurrency())
        assertTrue(repository.isSetupComplete())
    }

    @Test
    fun `markSetupComplete sets the flag when nothing else was persisted yet`() = runTest {
        repository.markSetupComplete()

        assertTrue(repository.isSetupComplete())
        assertNull(repository.getBaseCurrency())
    }
}
