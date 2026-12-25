package com.nomoney.android.ingestion

import com.nomoney.ingestion.domain.DocumentWord
import com.nomoney.ingestion.domain.StatementDocument
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class StatementDocumentDraftsTest {
    private val currency = CurrencyCode("VES")
    private val account = Account("a", "Demo", AccountType.CASH, currency, Money.zero(currency), LocalDate(2026, 1, 1))
    private fun loaded(raw: String): LoadedStatement {
        val preview = StatementDocument.parse(listOf(listOf(DocumentWord(raw, 0, 0, 800, 20))), currency.value)
        return LoadedStatement(preview, "fixture", account.id, account.profileId)
    }

    @Test
    fun `visual documents produce review drafts only with stable identities`() {
        val input = loaded("17/12/2026 Café -12,50")
        val first = StatementImport.drafts(input, account).single()
        val again = StatementImport.drafts(input, account).single()
        assertEquals(first.id, again.id)
        assertEquals("STATEMENT", first.source)
        assertEquals("EXPENSE", first.mode)
        assertEquals("2026-12-17", first.reviewDate)
        assertEquals("12.50", first.amount)
        assertEquals("a", first.reviewAccountId)
    }

    @Test
    fun `a document selected for one account cannot silently stage into another`() {
        val input = loaded("17/12/2026 Café -12,50")
        assertFailsWith<IllegalArgumentException> { StatementImport.drafts(input, account.copy(id = "b")) }
    }

    @Test
    fun `a document from another profile cannot stage into the active profile`() {
        val input = loaded("17/12/2026 Café -12,50")
        assertFailsWith<IllegalArgumentException> { StatementImport.drafts(input, account.copy(profileId = "another")) }
    }

    @Test
    fun `an ambiguous visual document cannot stage a partial import`() {
        val input = loaded("17/12/2026 Café 12,50")
        assertFailsWith<IllegalArgumentException> { StatementImport.drafts(input, account) }
    }

    @Test
    fun `explicit reference identity matches a CSV export of the same movement`() {
        val visual = loaded("17/12/2026 Café REF:999 -12,50")
        val csv = LoadedStatement(com.nomoney.ingestion.domain.StatementCsv.parse(
            "date,description,amount,currency,reference\n2026-12-17,Café,-12.50,VES,999"), "different")
        assertEquals(StatementImport.drafts(visual, account).single().id, StatementImport.drafts(csv, account).single().id)
        assertNotEquals(StatementImport.drafts(visual, account).single().id,
            StatementImport.drafts(loaded("17/12/2026 Café REF:998 -12,50"), account).single().id)
    }
}
