package com.nomoney.ledger.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.usecase.EditTransactionUseCase
import com.nomoney.ledger.usecase.FakeLedgerEntryRepository
import com.nomoney.money.CurrencyCode
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LedgerProvenanceTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val name = "p.db"

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = context.getDatabasePath(name),
        driver = AndroidSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = {
            Room.databaseBuilder<AppDatabase>(context = context, name = name)
                .setDriver(AndroidSQLiteDriver()).build()
        },
    )

    private fun entry() = LedgerEntry(
        id = "entry", entryType = EntryType.INCOME,
        postings = listOf(Posting("posting", "entry", "account", BigDecimal.ONE, CurrencyCode("USD"))),
        occurredAt = Instant.fromEpochMilliseconds(1), recordedAt = Instant.fromEpochMilliseconds(1),
    )

    @Test
    fun mapping() {
        val original = entry().copy(tagsKnown = false, debtInfoKnown = true)
        val restored = original.toEntity().toDomain(original.postings)
        assertFalse(restored.tagsKnown)
        assertTrue(restored.debtInfoKnown)
        val reversed = original.copy(tagsKnown = true, debtInfoKnown = false)
        val restoredReversed = reversed.toEntity().toDomain(reversed.postings)
        assertTrue(restoredReversed.tagsKnown)
        assertFalse(restoredReversed.debtInfoKnown)
        assertTrue(entry().tagsKnown)
        assertTrue(entry().debtInfoKnown)
    }

    @Test
    fun editing() = runBlocking {
        val existing = entry().copy(tagsKnown = false, debtInfoKnown = false)
        val repository = FakeLedgerEntryRepository(listOf(existing))
        val incoming = entry().copy(note = "changed")
        assertEquals(EditTransactionUseCase.Result.Updated, EditTransactionUseCase(repository)(incoming))
        val saved = requireNotNull(repository.getById(existing.id))
        assertEquals("changed", saved.note)
        assertFalse(saved.tagsKnown)
        assertFalse(saved.debtInfoKnown)
    }

    @Test
    fun knownValuesRemainKnownOnEdit() = runBlocking {
        val original = entry().copy(tags = listOf("kept"))
        val repository = FakeLedgerEntryRepository(listOf(original))
        assertEquals(EditTransactionUseCase.Result.Updated, EditTransactionUseCase(repository)(original.copy(note = "changed")))
        val saved = requireNotNull(repository.getById(original.id))
        assertEquals(listOf("kept"), saved.tags)
        assertTrue(saved.tagsKnown)
        assertTrue(saved.debtInfoKnown)
    }

    @Test
    fun migration() {
        val old = helper.createDatabase(4)
        for ((id, tags, debt) in listOf(
            Triple("both", "[]", "NULL"),
            Triple("tags", "[\"kept\"]", "NULL"),
            Triple("debt", "[]", "'OWE'"),
            Triple("space", " [ ] ", "NULL"),
        )) {
            old.execSQL("INSERT INTO ledger_entries (id, entry_type, occurred_at, recorded_at, reconciliation_status, source_of_entry, tags, debt_direction) VALUES ('$id', 'INCOME', 1, 1, 'UNRECONCILED', 'MANUAL', '$tags', $debt)")
        }
        old.execSQL("INSERT INTO accounts (id, name, account_type, currency_code, opening_balance_amount, opening_balance_currency_code, opening_date) VALUES ('account', 'Cash', 'CHECKING', 'USD', '12.345', 'USD', '2024-01-01')")
        old.execSQL("INSERT INTO postings (id, ledger_entry_id, account_id, amount, currency_code) VALUES ('posting', 'both', 'account', '9.876', 'USD')")
        old.close()
        val db = helper.runMigrationsAndValidate(5, listOf(MIGRATION_4_5))
        val rows = db.prepare("SELECT id, tags, debt_direction, tags_known, debt_info_known FROM ledger_entries ORDER BY id")
        val expected = listOf(Triple("both", 0L, 0L), Triple("debt", 0L, 1L), Triple("space", 0L, 0L), Triple("tags", 1L, 0L))
        for ((id, tagsKnown, debtKnown) in expected) {
            assertTrue(rows.step())
            assertEquals(id, rows.getText(0))
            assertEquals(when (id) { "tags" -> "[\"kept\"]"; "space" -> " [ ] "; else -> "[]" }, rows.getText(1))
            if (id == "debt") assertEquals("OWE", rows.getText(2)) else assertTrue(rows.isNull(2))
            assertEquals(tagsKnown, rows.getLong(3))
            assertEquals(debtKnown, rows.getLong(4))
        }
        assertFalse(rows.step())
        rows.close()
        val financial = db.prepare("SELECT a.opening_balance_amount, p.amount, p.currency_code FROM accounts a JOIN postings p ON p.account_id = a.id WHERE p.id = 'posting'")
        assertTrue(financial.step())
        assertEquals("12.345", financial.getText(0))
        assertEquals("9.876", financial.getText(1))
        assertEquals("USD", financial.getText(2))
        assertFalse(financial.step())
        financial.close()
        db.close()
    }
}
