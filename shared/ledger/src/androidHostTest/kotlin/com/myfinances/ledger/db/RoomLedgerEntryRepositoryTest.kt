package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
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
    private val reportedCorruptions = mutableListOf<String>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        reportedCorruptions.clear()
        repository = RoomLedgerEntryRepository(
            ledgerEntryDao = database.ledgerEntryDao(),
            postingDao = database.postingDao(),
            ledgerWriteDao = database.ledgerWriteDao(),
            categoryAllocationDao = database.categoryAllocationDao(),
            corruptionReporter = { reportedCorruptions.add(it) },
        )
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    /**
     * The recovery path exists so one corrupt row cannot fail the whole
     * `Flow<List<LedgerEntry>>`. Because nothing downstream can tell the row was damaged,
     * the report is the only trace it happened — so it must reach the injected port, not a
     * stdout the platform never collects.
     */
    @Test
    fun `getAll reports a corrupt row through the injected reporter and still returns it`() = runTest {
        repository.saveEntry(stubTransfer())
        // A debt direction with no counterparty: a shape reconstructDebtInfo rejects, and one
        // no domain write can produce — only a partial migration or an external edit can.
        // Written through the DAO to bypass the domain invariants that make it unreachable.
        val stored = database.ledgerEntryDao().getById("entry-1")!!
        database.ledgerWriteDao().updateEntryRow(
            stored.copy(debtDirection = "OWE", debtCounterpartyName = null, debtStatus = "OPEN"),
        )

        val entries = repository.getAll().first()

        assertEquals(1, entries.size, "the corrupt row must still be returned")
        assertNull(entries.first().debtInfo, "only the debt classification is sacrificed")
        assertEquals(1, reportedCorruptions.size, "the corruption must be reported exactly once")
        assertTrue(
            reportedCorruptions.first().contains("entry-1"),
            "the report must identify the row: ${reportedCorruptions.first()}",
        )
    }

    /**
     * Pins the contract every [com.myfinances.ledger.repository.LedgerEntryRepository] test
     * double must mirror: `update` replaces *a stored* entry. Given an id that was never
     * stored, `updateEntryRow` (Room's `@Update`) matches nothing, and the postings that
     * follow it in the same transaction hit the `ledger_entry_id` foreign key — so the
     * write fails loudly and the database is left untouched. A double that upserts instead
     * reports success for a call production rejects.
     *
     * The exact type is SQLite-implementation-defined; what is pinned is that it throws.
     */
    @Test
    fun `update on an unknown id fails instead of inserting the entry`() = runTest {
        assertFailsWith<Exception> {
            repository.update(stubTransfer(id = "ghost"))
        }

        assertNull(repository.getById("ghost"))
        assertTrue(database.postingDao().getByEntry("ghost").isEmpty(), "no orphan postings may survive")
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
        // A real entry must own "post-1" first — PostingEntity now has a FOREIGN KEY on
        // ledger_entry_id (S1 fix), so a posting can no longer point at a nonexistent entry.
        repository.saveEntry(stubTransfer(id = "other-entry", postingIds = "post-1" to "post-0"))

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

    private fun stubSplitExpense(id: String = "entry-split") = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(
                id = "post-split",
                ledgerEntryId = id,
                accountId = "acc-1",
                amount = BigDecimal.parseString("-100.00"),
                currency = CurrencyCode("USD"),
            ),
        ),
        occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        categoryId = null,
        categoryAllocations = listOf(
            CategoryAllocation("cat-groceries", Money(BigDecimal.parseString("60.00"), CurrencyCode("USD"))),
            CategoryAllocation("cat-household", Money(BigDecimal.parseString("40.00"), CurrencyCode("USD"))),
        ),
    )

    @Test
    fun `saveEntry persists a split expense with its category allocations`() = runTest {
        repository.saveEntry(stubSplitExpense())

        val loaded = repository.getById("entry-split")

        assertEquals(2, loaded?.categoryAllocations?.size)
        assertEquals(
            setOf("cat-groceries", "cat-household"),
            loaded?.categoryAllocations?.map { it.categoryId }?.toSet(),
        )
    }

    @Test
    fun `getAll includes category allocations for split entries`() = runTest {
        repository.saveEntry(stubSplitExpense())

        val all = repository.getAll().first()

        assertEquals(2, all.single { it.id == "entry-split" }.categoryAllocations.size)
    }

    @Test
    fun `getByAccount includes category allocations for split entries`() = runTest {
        repository.saveEntry(stubSplitExpense())

        val forAccount = repository.getByAccount("acc-1").first()

        assertEquals(2, forAccount.single { it.id == "entry-split" }.categoryAllocations.size)
    }

    @Test
    fun `softDelete keeps category allocations intact`() = runTest {
        repository.saveEntry(stubSplitExpense())

        repository.softDelete("entry-split")

        val loaded = repository.getById("entry-split")
        assertEquals(2, loaded?.categoryAllocations?.size)
    }

    @Test
    fun `update replaces the category allocation set instead of colliding with the old rows`() = runTest {
        repository.saveEntry(stubSplitExpense())

        val edited = stubSplitExpense().copy(
            categoryAllocations = listOf(
                CategoryAllocation("cat-groceries", Money(BigDecimal.parseString("70.00"), CurrencyCode("USD"))),
                CategoryAllocation("cat-transport", Money(BigDecimal.parseString("30.00"), CurrencyCode("USD"))),
            ),
        )

        repository.update(edited)

        val loaded = repository.getById("entry-split")
        assertEquals(
            setOf("cat-groceries", "cat-transport"),
            loaded?.categoryAllocations?.map { it.categoryId }?.toSet(),
        )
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

    private fun stubIncome(id: String, accountId: String = "acc-1") = LedgerEntry(
        id = id,
        entryType = EntryType.INCOME,
        postings = listOf(
            Posting(
                id = "post-$id",
                ledgerEntryId = id,
                accountId = accountId,
                amount = BigDecimal.parseString("25.00"),
                currency = CurrencyCode("USD"),
            ),
        ),
        occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
    )

    @Test
    fun `getAll returns every row, recovering a single corrupt debt row instead of throwing`() = runTest {
        repository.saveEntry(stubIncome("entry-good-1"))
        repository.saveEntry(stubIncome("entry-corrupt"))
        repository.saveEntry(stubIncome("entry-good-2"))

        // Directly corrupt one row's debt_* columns at the entity level (LedgerEntryEntity
        // itself carries no invariant preventing this — only the domain LedgerEntry does),
        // simulating the kind of partial write that a crash mid-save or manual DB edit
        // could produce.
        val corruptRow = requireNotNull(database.ledgerEntryDao().getById("entry-corrupt"))
        database.ledgerEntryDao().update(
            corruptRow.copy(debtDirection = "OWE", debtCounterpartyName = null, debtStatus = "OPEN"),
        )

        val all = repository.getAll().first()

        assertEquals(setOf("entry-good-1", "entry-corrupt", "entry-good-2"), all.map { it.id }.toSet())
        assertNull(all.single { it.id == "entry-corrupt" }.debtInfo)
    }

    @Test
    fun `getByAccount returns every row, recovering a single corrupt debt row instead of throwing`() = runTest {
        repository.saveEntry(stubIncome("entry-good-1"))
        repository.saveEntry(stubIncome("entry-corrupt"))
        repository.saveEntry(stubIncome("entry-good-2"))

        val corruptRow = requireNotNull(database.ledgerEntryDao().getById("entry-corrupt"))
        database.ledgerEntryDao().update(
            corruptRow.copy(debtDirection = "OWE", debtCounterpartyName = null, debtStatus = "OPEN"),
        )

        val forAccount = repository.getByAccount("acc-1").first()

        assertEquals(setOf("entry-good-1", "entry-corrupt", "entry-good-2"), forAccount.map { it.id }.toSet())
        assertNull(forAccount.single { it.id == "entry-corrupt" }.debtInfo)
    }

    private fun stubIncomeForSource(id: String, incomeSourceId: String?) = stubIncome(id).copy(
        incomeSourceId = incomeSourceId,
    )

    @Test
    fun `hasActiveEntriesForIncomeSource is true when an active entry is attributed to it`() = runTest {
        repository.saveEntry(stubIncomeForSource("entry-1", incomeSourceId = "source-1"))

        assertTrue(repository.hasActiveEntriesForIncomeSource("source-1"))
    }

    @Test
    fun `hasActiveEntriesForIncomeSource is false when every attributed entry is soft deleted`() = runTest {
        repository.saveEntry(stubIncomeForSource("entry-1", incomeSourceId = "source-1"))
        repository.softDelete("entry-1")

        assertFalse(repository.hasActiveEntriesForIncomeSource("source-1"))
    }

    @Test
    fun `hasActiveEntriesForIncomeSource is false when the source has no entries at all`() = runTest {
        repository.saveEntry(stubIncomeForSource("entry-1", incomeSourceId = "source-1"))

        assertFalse(repository.hasActiveEntriesForIncomeSource("source-unrelated"))
    }
}
