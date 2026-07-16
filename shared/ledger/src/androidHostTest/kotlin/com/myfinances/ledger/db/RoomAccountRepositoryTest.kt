package com.myfinances.ledger.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
 * Integration tests for [RoomAccountRepository] against an in-memory Room database.
 *
 * Covers both the domain/entity mapping and the create -> get -> archive lifecycle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAccountRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomAccountRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        repository = RoomAccountRepository(database.accountDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubAccount(id: String = "acc-1") = Account(
        id = id,
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
        openingDate = LocalDate(2026, 1, 1),
    )

    @Test
    fun `create then getById returns the same account`() = runTest {
        repository.create(stubAccount())

        val loaded = repository.getById("acc-1")

        assertEquals("Wallet", loaded?.name)
        assertEquals(AccountType.CASH, loaded?.accountType)
        assertEquals(CurrencyCode("USD"), loaded?.currency)
        assertTrue(loaded!!.openingBalance.amount.compareTo(BigDecimal.parseString("100.00")) == 0)
        assertNull(loaded.archivedAt)
    }

    @Test
    fun `getById returns null when no account with that id exists`() = runTest {
        assertNull(repository.getById("missing"))
    }

    @Test
    fun `update on an existing account replaces its fields`() = runTest {
        repository.create(stubAccount())

        repository.update(stubAccount().copy(name = "Renamed"))

        assertEquals("Renamed", repository.getById("acc-1")?.name)
        assertEquals(1, repository.getAll().first().size)
    }

    /**
     * Pins the contract every [com.myfinances.ledger.repository.AccountRepository] test
     * double must mirror: `update` is backed by Room's `@Update`, which matches on the
     * primary key and touches zero rows when it finds none. It never inserts. A fake that
     * upserts instead lets a test pass against a row the real adapter would have dropped.
     */
    @Test
    fun `update on an unknown id does not insert the account`() = runTest {
        repository.update(stubAccount(id = "missing"))

        assertNull(repository.getById("missing"))
        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `archive removes the account from getActive but keeps it in getAll`() = runTest {
        repository.create(stubAccount())

        repository.archive("acc-1")

        val active = repository.getActive().first()
        val all = repository.getAll().first()
        assertTrue(active.none { it.id == "acc-1" })
        assertEquals(1, all.size)
        assertEquals("acc-1", all.first().id)
        assertTrue(all.first().archivedAt != null)
    }

    @Test
    fun `getActive and getAll reflect multiple accounts correctly`() = runTest {
        repository.create(stubAccount(id = "acc-1"))
        repository.create(stubAccount(id = "acc-2"))
        repository.archive("acc-2")

        val active = repository.getActive().first()
        val all = repository.getAll().first()

        assertEquals(listOf("acc-1"), active.map { it.id })
        assertEquals(setOf("acc-1", "acc-2"), all.map { it.id }.toSet())
    }

    @Test
    fun `concurrent archiveIfNotLastActive calls on the last two active accounts archive exactly one`() = runTest {
        repository.create(stubAccount(id = "acc-1"))
        repository.create(stubAccount(id = "acc-2"))

        // Both coroutines race to archive one of the only two active accounts. The
        // guarantee under test comes from the single atomic UPDATE statement in
        // AccountDao.archiveIfNotLastActive (the active-count check and the write happen
        // in the same SQL statement), not from any coroutine-level locking here.
        val resultA = async { repository.archiveIfNotLastActive("acc-1") }
        val resultB = async { repository.archiveIfNotLastActive("acc-2") }
        val outcomes = listOf(resultA.await(), resultB.await())

        assertEquals(1, outcomes.count { it }, "exactly one of the two concurrent archives should succeed")
        assertEquals(1, outcomes.count { !it }, "exactly one of the two concurrent archives should be rejected")
        val active = repository.getActive().first()
        assertTrue(active.size == 1, "one active account must always remain")
    }

    /**
     * The same two cases [com.myfinances.ledger.repository.AccountRepositoryDefaultTest]
     * pins on the port's default, asserted here against the real adapter so the two
     * implementations of this contract cannot drift apart again.
     */
    @Test
    fun `archiveIfNotLastActive reports false for an unknown id`() = runTest {
        repository.create(stubAccount(id = "acc-1"))
        repository.create(stubAccount(id = "acc-2"))

        assertTrue(!repository.archiveIfNotLastActive("missing"))

        assertEquals(2, repository.getActive().first().size, "no account may be touched")
    }

    @Test
    fun `archiveIfNotLastActive reports false for an already-archived account`() = runTest {
        repository.create(stubAccount(id = "acc-1"))
        repository.create(stubAccount(id = "acc-2"))
        repository.archive("acc-2")
        val originalArchivedAt = repository.getById("acc-2")?.archivedAt

        assertTrue(!repository.archiveIfNotLastActive("acc-2"))

        assertEquals(originalArchivedAt, repository.getById("acc-2")?.archivedAt)
    }

    @Test
    fun `archiveIfNotLastActive rejects archiving the resulting last active account`() = runTest {
        repository.create(stubAccount(id = "acc-1"))
        repository.create(stubAccount(id = "acc-2"))

        val firstArchived = repository.archiveIfNotLastActive("acc-2")
        val secondArchived = repository.archiveIfNotLastActive("acc-1")

        assertTrue(firstArchived, "archiving the second-to-last active account should succeed")
        assertTrue(!secondArchived, "archiving the resulting last active account should be rejected")
        val active = repository.getActive().first()
        assertEquals(listOf("acc-1"), active.map { it.id })
    }
}
