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
 * Behavioral tests for [AccountDao] against an in-memory Room database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccountDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: AccountDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = AppDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        dao = database.accountDao()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubAccount(
        id: String = "acc-1",
        archivedAt: Long? = null,
        v2BankInstitutionId: String? = null,
        v2BankAccountId: String? = null,
    ) = AccountEntity(
        id = id,
        name = "Wallet",
        accountType = "CASH",
        currencyCode = "USD",
        openingBalanceAmount = "100.00000000",
        openingBalanceCurrencyCode = "USD",
        openingDate = "2026-01-01",
        archivedAt = archivedAt,
        v2BankInstitutionId = v2BankInstitutionId,
        v2BankAccountId = v2BankAccountId,
    )

    @Test
    fun `insert then getById returns the stored account`() = runTest {
        dao.insert(stubAccount())

        val loaded = dao.getById("acc-1")

        assertEquals("Wallet", loaded?.name)
        assertEquals("USD", loaded?.currencyCode)
    }

    @Test
    fun `getById returns null when no account with that id exists`() = runTest {
        val loaded = dao.getById("missing")

        assertNull(loaded)
    }

    @Test
    fun `v2 bank fields are null by default and can be stored when present`() = runTest {
        dao.insert(stubAccount(id = "acc-2", v2BankInstitutionId = "inst-1", v2BankAccountId = "bank-acc-1"))
        dao.insert(stubAccount(id = "acc-3"))

        val withBankFields = dao.getById("acc-2")
        val withoutBankFields = dao.getById("acc-3")

        assertEquals("inst-1", withBankFields?.v2BankInstitutionId)
        assertEquals("bank-acc-1", withBankFields?.v2BankAccountId)
        assertNull(withoutBankFields?.v2BankInstitutionId)
        assertNull(withoutBankFields?.v2BankAccountId)
    }

    @Test
    fun `update overwrites the stored account fields`() = runTest {
        dao.insert(stubAccount())

        dao.update(stubAccount().copy(name = "Renamed Wallet"))

        val loaded = dao.getById("acc-1")
        assertEquals("Renamed Wallet", loaded?.name)
    }

    @Test
    fun `getAll returns every account including archived ones`() = runTest {
        dao.insert(stubAccount(id = "acc-1"))
        dao.insert(stubAccount(id = "acc-2", archivedAt = 1_000L))

        val all = dao.getAll().first()

        assertEquals(2, all.size)
    }

    @Test
    fun `getActive excludes archived accounts`() = runTest {
        dao.insert(stubAccount(id = "acc-1"))
        dao.insert(stubAccount(id = "acc-2", archivedAt = 1_000L))

        val active = dao.getActive().first()

        assertEquals(1, active.size)
        assertEquals("acc-1", active.first().id)
    }
}
