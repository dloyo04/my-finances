package com.myfinances.exchange.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.myfinances.exchange.domain.ExchangeRateSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
 * Integration tests for [RoomExchangeRateSourceRepository] against an in-memory Room
 * database.
 *
 * Covers both the domain/entity mapping and the create -> get -> archive lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomExchangeRateSourceRepositoryTest {

    private lateinit var database: ExchangeDatabase
    private lateinit var repository: RoomExchangeRateSourceRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = ExchangeDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomExchangeRateSourceRepository(database.exchangeRateSourceDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubSource(id: String = "src-1") = ExchangeRateSource(
        id = id,
        name = "BCV",
        note = "Official",
    )

    @Test
    fun `create then getById returns the same source`() = runTest {
        repository.create(stubSource())

        val loaded = repository.getById("src-1")

        assertEquals("BCV", loaded?.name)
        assertEquals("Official", loaded?.note)
        assertNull(loaded?.archivedAt)
    }

    @Test
    fun `getById returns null when no source with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `createAll inserts every source atomically`() = runTest {
        repository.createAll(
            listOf(
                ExchangeRateSource(id = "s1", name = "BCV"),
                ExchangeRateSource(id = "s2", name = "Paralelo"),
            ),
        )

        assertEquals(2, repository.getAll().first().size)
    }

    @Test
    fun `update persists a rename`() = runTest {
        repository.create(stubSource())

        val loaded = repository.getById("src-1")!!
        repository.update(loaded.copy(name = "BCV Oficial"))

        assertEquals("BCV Oficial", repository.getById("src-1")?.name)
    }

    @Test
    fun `archive removes the source from getActive but keeps it in getAll`() = runTest {
        repository.create(stubSource())

        repository.archive("src-1")

        val active = repository.getActive().first()
        val all = repository.getAll().first()
        assertTrue(active.none { it.id == "src-1" })
        assertEquals(1, all.size)
        assertTrue(all.first().archivedAt != null)
    }
}
