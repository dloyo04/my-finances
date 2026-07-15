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

/**
 * Behavioral tests for [PostingDao] against an in-memory Room database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PostingDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var postingDao: PostingDao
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
        postingDao = database.postingDao()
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
        entryType = "TRANSFER",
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
    fun `insert then getByEntry returns both legs of a transfer`() = runTest {
        ledgerEntryDao.insert(stubEntry("entry-1"))
        postingDao.insert(PostingEntity("post-1", "entry-1", "acc-1", "-50.00000000", "USD"))
        postingDao.insert(PostingEntity("post-2", "entry-1", "acc-2", "50.00000000", "USD"))

        val postings = postingDao.getByEntry("entry-1")

        assertEquals(2, postings.size)
        assertEquals(setOf("acc-1", "acc-2"), postings.map { it.accountId }.toSet())
    }

    @Test
    fun `getByAccount returns only postings for that account`() = runTest {
        ledgerEntryDao.insert(stubEntry("entry-1"))
        ledgerEntryDao.insert(stubEntry("entry-2"))
        postingDao.insert(PostingEntity("post-1", "entry-1", "acc-1", "-50.00000000", "USD"))
        postingDao.insert(PostingEntity("post-2", "entry-2", "acc-2", "50.00000000", "USD"))

        val forAccount1 = postingDao.getByAccount("acc-1")

        assertEquals(1, forAccount1.size)
        assertEquals("post-1", forAccount1.first().id)
    }
}
