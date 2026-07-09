package com.myfinances.budgets.db

import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.Dispatchers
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
 * Integration tests for [RoomBudgetsBackupWriter] against an in-memory Room database.
 *
 * Restoring a backup must fully replace this module's data: every existing budget is
 * wiped before the backup's budgets are inserted, ids are preserved exactly, and the
 * wipe+insert runs as a single transaction so a failure leaves no partial write.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomBudgetsBackupWriterTest {

    private lateinit var database: BudgetsDatabase
    private lateinit var writer: RoomBudgetsBackupWriter
    private lateinit var repository: RoomBudgetRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            context = ApplicationProvider.getApplicationContext(),
            klass = BudgetsDatabase::class.java,
        )
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Unconfined)
            .build()
        writer = RoomBudgetsBackupWriter(database.budgetWriteDao())
        repository = RoomBudgetRepository(database.budgetDao())
    }

    @After
    fun tearDown() {
        if (::database.isInitialized && database.isOpen) {
            database.close()
        }
    }

    private fun stubBudget(
        id: String,
        categoryId: String = "cat-1",
        month: LocalDate = LocalDate(2026, 7, 1),
        limit: BigDecimal = BigDecimal.parseString("100.00"),
    ) = Budget(
        id = id,
        categoryId = categoryId,
        month = month,
        limit = Money(limit, CurrencyCode("USD")),
    )

    @Test
    fun `replaceAll wipes pre-existing budgets`() = runTest {
        repository.create(stubBudget("bud-old"))

        writer.replaceAll(budgets = emptyList())

        assertTrue(repository.getAll().first().isEmpty())
    }

    @Test
    fun `replaceAll inserts the given budgets with their original ids preserved`() = runTest {
        repository.create(stubBudget("bud-old"))

        writer.replaceAll(budgets = listOf(stubBudget("bud-new")))

        assertNull(repository.getById("bud-old"))
        assertEquals(stubBudget("bud-new"), repository.getById("bud-new"))
    }

    @Test
    fun `replaceAll wipes and inserts within a single transaction so a failure leaves no partial write`() = runTest {
        repository.create(stubBudget("bud-old"))

        val duplicateIdBudgets = listOf(
            stubBudget("bud-dup", categoryId = "cat-1", month = LocalDate(2026, 7, 1)),
            stubBudget("bud-dup", categoryId = "cat-2", month = LocalDate(2026, 8, 1)),
        )

        var threw = false
        try {
            writer.replaceAll(budgets = duplicateIdBudgets)
        } catch (e: Exception) {
            threw = true
        }

        assertTrue(threw, "Expected the duplicate budget id insert to throw")
        // one transaction: the wipe of "bud-old" that ran before the failing insert must
        // also be rolled back — it must still be there, untouched
        assertEquals(stubBudget("bud-old"), repository.getById("bud-old"))
    }
}
