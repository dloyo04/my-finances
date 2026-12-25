package com.nomoney.android.ingestion

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.ingestion.domain.StatementCsv
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = com.nomoney.android.notifications.DraftTestApplication::class)
class StatementImportTest {
    private val currency = CurrencyCode("USD")
    private val account = Account("a", "Demo", AccountType.CASH, currency, Money.zero(currency), LocalDate(2024, 1, 1))
    private lateinit var store: BankNotificationDraftStore

    @Before fun setup() {
        store = BankNotificationDraftStore(ApplicationProvider.getApplicationContext<Application>())
        store.clearAll()
    }
    @After fun teardown() { store.clearAll() }

    @Test fun `reimport is idempotent but two identical rows remain distinct`() {
        val loaded = LoadedStatement(StatementCsv.parse("date,description,amount,currency\n2026-12-01,Cafe,-5,USD\n2026-12-01,Cafe,-5,USD"), "file")
        val rows = StatementImport.drafts(loaded, account)
        assertNotEquals(rows[0].id, rows[1].id)
        assertEquals(rows.map { it.id }, StatementImport.drafts(loaded, account).map { it.id })
        assertTrue(store.addStatementDrafts(rows))
        assertTrue(store.addStatementDrafts(rows))
        assertEquals(2, store.drafts.value.size)
        assertNotEquals(rows.first().id, StatementImport.drafts(loaded, account.copy(id = "b")).first().id)
    }

    @Test fun `sensitive statement fields are protected across reopen and unreadable data is not overwritten`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("nomoney_bank_drafts_prefs", 0)
        val loaded = LoadedStatement(StatementCsv.parse("date,description,amount,currency\n2026-12-01,PrivateMerchant,-5,USD"), "file")
        val row = StatementImport.drafts(loaded, account).single()
        assertTrue(store.addStatementDrafts(listOf(row)))
        assertFalse(prefs.all.values.any { it.toString().contains("PrivateMerchant") })
        assertEquals(listOf(row), BankNotificationDraftStore(app).drafts.value)
        val saved = prefs.getString("pending_bank_drafts_json", null)!!
        try {
            prefs.edit().putString("pending_bank_drafts_json", "unreadable").commit()
            assertFalse(store.addDraft(row.copy(id = "new")))
            assertEquals("unreadable", prefs.getString("pending_bank_drafts_json", null))
        } finally {
            prefs.edit().putString("pending_bank_drafts_json", saved).commit()
        }
        assertEquals(listOf(row), BankNotificationDraftStore(app).drafts.value)
    }

    @Test fun `failed protection refuses dismissal and leaves the original draft available`() {
        val app = ApplicationProvider.getApplicationContext<com.nomoney.android.notifications.DraftTestApplication>()
        val loaded = LoadedStatement(StatementCsv.parse("date,description,amount,currency\n2026-12-01,Cafe,-5,USD"), "file")
        val row = StatementImport.drafts(loaded, account).single()
        assertTrue(store.addStatementDrafts(listOf(row)))
        app.canProtect = false
        try {
            assertFalse(store.removeDraft(row.id))
            assertEquals(listOf(row), store.drafts.value)
            assertEquals(listOf(row), BankNotificationDraftStore(app).drafts.value)
        } finally {
            app.canProtect = true
        }
        assertTrue(store.removeDraft(row.id))
        assertTrue(BankNotificationDraftStore(app).drafts.value.isEmpty())
    }

    @Test fun `removed statement rows stay dismissed when reimported after restart`() {
        val loaded = LoadedStatement(StatementCsv.parse("date,description,amount,currency\n2026-12-01,Cafe,-5,USD"), "file")
        val row = StatementImport.drafts(loaded, account).single()
        assertTrue(store.addStatementDrafts(listOf(row)))
        store.removeDraft(row.id)
        val reopened = BankNotificationDraftStore(ApplicationProvider.getApplicationContext<Application>())
        val other = StatementImport.drafts(loaded, account.copy(id = "b")).single()
        assertTrue(reopened.addStatementDrafts(listOf(row, other)))
        assertEquals(listOf(other), reopened.drafts.value)
    }

    @Test fun `new bank alerts do not evict statement drafts`() {
        val row = PendingBankDraft("import", "Demo", "EXPENSE", "1", "USD", "cafe", 1,
            profileId = "profile", reviewDate = "2026-12-01", reviewAccountId = "a", source = "STATEMENT")
        assertTrue(store.addStatementDrafts(listOf(row)))
        repeat(14) { index ->
            assertTrue(store.addDraft(PendingBankDraft("bank-$index", "Bank", "EXPENSE", (index + 2).toString(), "USD", receivedAtEpochMs = index.toLong())))
        }
        assertTrue(store.drafts.value.any { it.id == row.id })
        assertEquals(13, store.drafts.value.size)
    }

    @Test fun `an over-capacity batch never partially stages rows`() {
        val rows = (1..501).map { index ->
            PendingBankDraft("row-$index", "Demo", "EXPENSE", "1", "USD", receivedAtEpochMs = 1,
                profileId = "profile", reviewDate = "2026-12-01", reviewAccountId = "a", source = "STATEMENT")
        }
        assertFalse(store.addStatementDrafts(rows))
        assertTrue(store.drafts.value.isEmpty())
    }
}
