package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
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
import kotlinx.datetime.LocalDate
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
 * Integration tests for [RoomLedgerBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: everything already stored is
 * wiped before the backup's accounts and entries are inserted, and every restored id must
 * match exactly what the backup describes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomLedgerBackupWriterTest {

    private lateinit var database: AppDatabase
    private lateinit var writer: RoomLedgerBackupWriter
    private lateinit var entryRepository: RoomLedgerEntryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        writer = RoomLedgerBackupWriter(ledgerWriteDao = database.ledgerWriteDao())
        entryRepository = RoomLedgerEntryRepository(
            ledgerEntryDao = database.ledgerEntryDao(),
            postingDao = database.postingDao(),
            ledgerWriteDao = database.ledgerWriteDao(),
            categoryAllocationDao = database.categoryAllocationDao(),
            // This test writes and reads back its own well-formed entries; a corruption
            // report here would mean the writer produced a row the mapper rejects.
            corruptionReporter = { error("unexpected corruption report: $it") },
        )
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubAccount(id: String) = Account(
        id = id,
        name = "Bank $id",
        accountType = AccountType.BANK,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
        openingDate = LocalDate(2024, 1, 1),
    )

    private fun stubSplitExpense(id: String, accountId: String) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(
                id = "posting-$id",
                ledgerEntryId = id,
                accountId = accountId,
                amount = BigDecimal.parseString("-100.00"),
                currency = CurrencyCode("USD"),
            ),
        ),
        occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        categoryAllocations = listOf(
            CategoryAllocation("cat-groceries", Money(BigDecimal.parseString("60.00"), CurrencyCode("USD"))),
            CategoryAllocation("cat-household", Money(BigDecimal.parseString("40.00"), CurrencyCode("USD"))),
        ),
    )

    @Test
    fun `replaceAll wipes pre-existing accounts, entries, postings and category allocations`() = runTest {
        database.accountDao().insert(stubAccount("acc-old").toEntity())
        entryRepository.saveEntry(stubSplitExpense("entry-old", "acc-old"))

        writer.replaceAll(accounts = emptyList(), entries = emptyList())

        assertNull(database.accountDao().getById("acc-old"))
        assertTrue(entryRepository.getAll().first().isEmpty())
        assertEquals(0, database.postingDao().getByAccount("acc-old").size)
        assertEquals(0, database.categoryAllocationDao().getByEntry("entry-old").size)
    }

    @Test
    fun `replaceAll inserts the given accounts and entries with their original ids preserved`() = runTest {
        database.accountDao().insert(stubAccount("acc-old").toEntity())
        entryRepository.saveEntry(stubSplitExpense("entry-old", "acc-old"))

        val newAccount = stubAccount("acc-new")
        val newEntry = stubSplitExpense("entry-new", "acc-new")

        writer.replaceAll(accounts = listOf(newAccount), entries = listOf(newEntry))

        assertNull(database.accountDao().getById("acc-old"))
        assertEquals(newAccount, database.accountDao().getById("acc-new")?.toDomain())

        val restored = entryRepository.getById("entry-new")
        assertEquals("posting-entry-new", restored?.postings?.single()?.id)
        assertEquals(
            setOf("cat-groceries", "cat-household"),
            restored?.categoryAllocations?.map { it.categoryId }?.toSet(),
        )
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        database.accountDao().insert(stubAccount("acc-old").toEntity())

        val duplicateIdEntries = listOf(
            stubSplitExpense("entry-dup", "acc-new"),
            stubSplitExpense("entry-dup", "acc-new"),
        )

        var threw = false
        try {
            writer.replaceAll(accounts = listOf(stubAccount("acc-new")), entries = duplicateIdEntries)
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate entry id insert to throw")
        // the whole write is one transaction: the new account insert that ran before the
        // failing entry insert must be rolled back too, and so must the wipe of "acc-old"
        // that ran at the start of the same transaction — it must still be there, untouched
        assertNull(database.accountDao().getById("acc-new"))
        assertEquals(stubAccount("acc-old"), database.accountDao().getById("acc-old")?.toDomain())
    }
}
