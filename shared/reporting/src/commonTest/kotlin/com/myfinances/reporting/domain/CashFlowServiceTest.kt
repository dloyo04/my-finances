package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CashFlowServiceTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")

    private fun entry(
        id: String,
        accountId: String,
        amount: String,
        occurredAt: LocalDate,
        currency: CurrencyCode = usd,
    ) = LedgerEntry(
        id = id,
        entryType = if (BigDecimal.parseString(amount).compareTo(BigDecimal.ZERO) > 0) EntryType.INCOME else EntryType.EXPENSE,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString(amount), currency = currency)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    @Test
    fun `bucket produces one entry per day for DAILY interval`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-1", "-40", LocalDate(2026, 1, 2)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 2), CashFlowInterval.DAILY, usd).entries

        assertEquals(2, result.size)
        assertEquals(Money(BigDecimal.parseString("100"), usd), result[0].inflows)
        assertEquals(Money.zero(usd), result[0].outflows)
        assertEquals(Money(BigDecimal.parseString("100"), usd), result[0].runningBalance)
        assertEquals(Money(BigDecimal.parseString("40"), usd), result[1].outflows)
        assertEquals(Money(BigDecimal.parseString("60"), usd), result[1].runningBalance)
    }

    @Test
    fun `bucket derives the opening balance from entries dated before from`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e0", "acc-1", "1000", LocalDate(2025, 12, 20)), // before the period -> feeds opening balance
            entry("e1", "acc-1", "50", LocalDate(2026, 1, 1)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd).entries

        assertEquals(Money(BigDecimal.parseString("1050"), usd), result.single().runningBalance)
    }

    @Test
    fun `bucket groups by calendar month for MONTHLY interval`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 15)),
            entry("e2", "acc-1", "-50", LocalDate(2026, 2, 5)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 2, 28), CashFlowInterval.MONTHLY, usd).entries

        assertEquals(2, result.size)
        assertEquals(LocalDate(2026, 1, 1), result[0].date)
        assertEquals(LocalDate(2026, 2, 1), result[1].date)
        assertEquals(Money(BigDecimal.parseString("50"), usd), result[1].runningBalance)
    }

    @Test
    fun `bucket filters by accountFilter when provided`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-2", "500", LocalDate(2026, 1, 1)),
        )

        val result = service.bucket(
            entries,
            LocalDate(2026, 1, 1),
            LocalDate(2026, 1, 1),
            CashFlowInterval.DAILY,
            usd,
            accountFilter = setOf("acc-1"),
        ).entries

        assertEquals(Money(BigDecimal.parseString("100"), usd), result.single().inflows)
    }

    @Test
    fun `getCashFlow delegates to repository`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(entry("e1", "acc-1", "100", LocalDate(2026, 1, 1))))
        val service = CashFlowService(repository, FakeExchangeRateQuoteRepository())

        val result = service.getCashFlow(LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("100"), usd), result.entries.single().inflows)
    }

    @Test
    fun `bucket converts postings in another currency into the reporting currency`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val quotes = listOf(
            ExchangeRateQuote(
                id = "q1",
                sourceId = "paralelo",
                baseCurrency = usd,
                quoteCurrency = ves,
                rate = BigDecimal.parseString("50"),
                effectiveDate = LocalDate(2026, 1, 1),
            ),
        )
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-1", "5000", LocalDate(2026, 1, 1), currency = ves), // -> 100 USD
        )

        val report = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd, quotes, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("200"), usd), report.entries.single().inflows)
        assertTrue(report.skippedPostingIds.isEmpty())
    }

    @Test
    fun `bucket excludes postings with no available rate and records their id`() {
        val service = CashFlowService(FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-1", "5000", LocalDate(2026, 1, 1), currency = ves), // no quote supplied
        )

        val report = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("100"), usd), report.entries.single().inflows)
        assertEquals(listOf("e2-p"), report.skippedPostingIds)
    }
}
