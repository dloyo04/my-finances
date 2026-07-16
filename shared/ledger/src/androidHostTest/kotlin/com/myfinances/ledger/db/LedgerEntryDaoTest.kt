package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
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

/**
 * Behavioral tests for [LedgerEntryDao] against an in-memory Room database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LedgerEntryDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var ledgerEntryDao: LedgerEntryDao
    private lateinit var postingDao: PostingDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        ledgerEntryDao = database.ledgerEntryDao()
        postingDao = database.postingDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubEntry(
        id: String = "entry-1",
        v2ExternalId: String? = null,
        reconciliationStatus: String = "UNRECONCILED",
        sourceOfEntry: String = "MANUAL",
        occurredAt: Long = 1_700_000_000_000L,
    ) = LedgerEntryEntity(
        id = id,
        entryType = "EXPENSE",
        occurredAt = occurredAt,
        recordedAt = occurredAt,
        payee = "Grocery Store",
        note = null,
        categoryId = "cat-1",
        incomeSourceId = null,
        v2ExternalId = v2ExternalId,
        reconciliationStatus = reconciliationStatus,
        sourceOfEntry = sourceOfEntry,
        recurringOccurrenceId = null,
        archivedAt = null,
    )

    private fun stubPosting(id: String, ledgerEntryId: String, accountId: String) = PostingEntity(
        id = id,
        ledgerEntryId = ledgerEntryId,
        accountId = accountId,
        amount = "-25.00000000",
        currencyCode = "USD",
    )

    @Test
    fun `insert then getById returns the stored entry`() = runTest {
        ledgerEntryDao.insert(stubEntry())

        val loaded = ledgerEntryDao.getById("entry-1")

        assertEquals("Grocery Store", loaded?.payee)
        assertEquals("EXPENSE", loaded?.entryType)
    }

    @Test
    fun `v2 fields default correctly and can be overridden`() = runTest {
        ledgerEntryDao.insert(stubEntry(id = "entry-1"))
        ledgerEntryDao.insert(
            stubEntry(
                id = "entry-2",
                v2ExternalId = "ext-123",
                reconciliationStatus = "RECONCILED",
                sourceOfEntry = "IMPORT",
            )
        )

        val defaulted = ledgerEntryDao.getById("entry-1")
        val overridden = ledgerEntryDao.getById("entry-2")

        assertNull(defaulted?.v2ExternalId)
        assertEquals("UNRECONCILED", defaulted?.reconciliationStatus)
        assertEquals("MANUAL", defaulted?.sourceOfEntry)

        assertEquals("ext-123", overridden?.v2ExternalId)
        assertEquals("RECONCILED", overridden?.reconciliationStatus)
        assertEquals("IMPORT", overridden?.sourceOfEntry)
    }

    @Test
    fun `update overwrites stored entry fields`() = runTest {
        ledgerEntryDao.insert(stubEntry())

        ledgerEntryDao.update(stubEntry().copy(note = "Updated note"))

        val loaded = ledgerEntryDao.getById("entry-1")
        assertEquals("Updated note", loaded?.note)
    }

    @Test
    fun `getAll emits every stored entry ordered by most recent first`() = runTest {
        ledgerEntryDao.insert(stubEntry(id = "entry-1", occurredAt = 1_000L))
        ledgerEntryDao.insert(stubEntry(id = "entry-2", occurredAt = 2_000L))

        val all = ledgerEntryDao.getAll().first()

        assertEquals(listOf("entry-2", "entry-1"), all.map { it.id })
    }

    @Test
    fun `getByAccount returns only entries with a posting on that account`() = runTest {
        ledgerEntryDao.insert(stubEntry(id = "entry-1"))
        ledgerEntryDao.insert(stubEntry(id = "entry-2"))
        postingDao.insert(stubPosting("post-1", "entry-1", "acc-1"))
        postingDao.insert(stubPosting("post-2", "entry-2", "acc-2"))

        val forAccount1 = ledgerEntryDao.getByAccount("acc-1").first()

        assertEquals(listOf("entry-1"), forAccount1.map { it.id })
    }
}
