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
@Config(sdk = [34], application = Application::class)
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
