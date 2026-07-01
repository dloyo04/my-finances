package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [RoomLedgerEntryRepository] against an in-memory Room database.
 *
 * Covers domain/entity mapping, reactive queries, and — critically — the atomicity of
 * saving a transfer (an entry with two postings).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomLedgerEntryRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomLedgerEntryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        repository = RoomLedgerEntryRepository(
            ledgerEntryDao = database.ledgerEntryDao(),
            postingDao = database.postingDao(),
            ledgerWriteDao = database.ledgerWriteDao(),
        )
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubTransfer(
        id: String = "entry-1",
        postingIds: Pair<String, String> = "post-1" to "post-2",
    ) = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(
                id = postingIds.first,
                ledgerEntryId = id,
                accountId = "acc-1",
                amount = BigDecimal.parseString("-50.00"),
                currency = CurrencyCode("USD"),
            ),
            Posting(
                id = postingIds.second,
                ledgerEntryId = id,
                accountId = "acc-2",
                amount = BigDecimal.parseString("50.00"),
                currency = CurrencyCode("USD"),
            ),
        ),
        occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
    )

    @Test
    fun `saveEntry persists a transfer with both postings`() = runTest {
        repository.saveEntry(stubTransfer())

        val loaded = repository.getById("entry-1")

        assertEquals(2, loaded?.postings?.size)
        assertEquals(setOf("acc-1", "acc-2"), loaded?.postings?.map { it.accountId }?.toSet())
    }

    @Test
    fun `getById returns null when no entry with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `getByAccount emits entries touching that account`() = runTest {
        repository.saveEntry(stubTransfer())

        val forAccount1 = repository.getByAccount("acc-1").first()

        assertEquals(listOf("entry-1"), forAccount1.map { it.id })
        assertEquals(2, forAccount1.first().postings.size)
    }

    @Test
    fun `softDelete archives the entry without removing its postings`() = runTest {
        repository.saveEntry(stubTransfer())

        repository.softDelete("entry-1")

        val loaded = repository.getById("entry-1")
        assertTrue(loaded?.archivedAt != null)
        assertEquals(2, loaded?.postings?.size)
    }

    @Test
    fun `saveEntry rolls back the whole transaction when one posting insert fails`() = runTest {
        // Pre-existing posting occupies "post-1", so the transfer below will collide
        // on its first posting id and must fail entirely — including the entry row.
        database.postingDao().insert(
            PostingEntity(
                id = "post-1",
                ledgerEntryId = "other-entry",
                accountId = "acc-9",
                amount = "1.00000000",
                currencyCode = "USD",
            )
        )

        var threw = false
        try {
            repository.saveEntry(stubTransfer(id = "entry-2", postingIds = "post-1" to "post-3"))
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the conflicting posting insert to throw")
        assertNull(repository.getById("entry-2"))
        assertEquals(0, database.postingDao().getByEntry("entry-2").size)
    }

    @Test
    fun `update replaces the posting set instead of colliding with the old rows`() = runTest {
        repository.saveEntry(stubTransfer())

        val edited = stubTransfer().copy(
            postings = listOf(
                Posting(
                    id = "post-3",
                    ledgerEntryId = "entry-1",
                    accountId = "acc-1",
                    amount = BigDecimal.parseString("-75.00"),
                    currency = CurrencyCode("USD"),
                ),
                Posting(
                    id = "post-4",
                    ledgerEntryId = "entry-1",
                    accountId = "acc-2",
                    amount = BigDecimal.parseString("75.00"),
                    currency = CurrencyCode("USD"),
                ),
            ),
        )

        repository.update(edited)

        val loaded = repository.getById("entry-1")
        assertEquals(setOf("post-3", "post-4"), loaded?.postings?.map { it.id }?.toSet())
        assertEquals(2, database.postingDao().getByEntry("entry-1").size)
    }
}
