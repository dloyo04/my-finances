package com.myfinances.ledger.db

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
import kotlin.test.assertTrue

/**
 * Behavioral tests for [CategoryAllocationDao] against an in-memory Room database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoryAllocationDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var categoryAllocationDao: CategoryAllocationDao
    private lateinit var ledgerEntryDao: LedgerEntryDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        categoryAllocationDao = database.categoryAllocationDao()
        ledgerEntryDao = database.ledgerEntryDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubEntry(id: String) = LedgerEntryEntity(
        id = id,
        entryType = "EXPENSE",
        occurredAt = 1_700_000_000_000L,
        recordedAt = 1_700_000_000_000L,
        payee = null,
        note = null,
        categoryId = null,
        incomeSourceId = null,
        v2ExternalId = null,
        reconciliationStatus = "UNRECONCILED",
        sourceOfEntry = "MANUAL",
        recurringOccurrenceId = null,
        archivedAt = null,
    )

    @Test
    fun `insertAll then getByEntry returns every allocation for that entry`() = runTest {
        ledgerEntryDao.insert(stubEntry("entry-1"))
        categoryAllocationDao.insertAll(
            listOf(
                CategoryAllocationEntity("alloc-1", "entry-1", "cat-groceries", "60.00000000", "USD"),
                CategoryAllocationEntity("alloc-2", "entry-1", "cat-household", "40.00000000", "USD"),
            )
        )

        val allocations = categoryAllocationDao.getByEntry("entry-1")

        assertEquals(2, allocations.size)
        assertEquals(setOf("cat-groceries", "cat-household"), allocations.map { it.categoryId }.toSet())
    }

    @Test
    fun `deleteByEntry removes only that entry's allocations`() = runTest {
        ledgerEntryDao.insert(stubEntry("entry-1"))
        ledgerEntryDao.insert(stubEntry("entry-2"))
        categoryAllocationDao.insertAll(
            listOf(
                CategoryAllocationEntity("alloc-1", "entry-1", "cat-groceries", "60.00000000", "USD"),
                CategoryAllocationEntity("alloc-2", "entry-2", "cat-transport", "20.00000000", "USD"),
            )
        )

        categoryAllocationDao.deleteByEntry("entry-1")

        assertTrue(categoryAllocationDao.getByEntry("entry-1").isEmpty())
        assertEquals(1, categoryAllocationDao.getByEntry("entry-2").size)
    }
}
