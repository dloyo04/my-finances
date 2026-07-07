package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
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

    private fun entry(id: String, accountId: String, amount: String, occurredAt: LocalDate) = LedgerEntry(
        id = id,
        entryType = if (BigDecimal.parseString(amount).compareTo(BigDecimal.ZERO) > 0) EntryType.INCOME else EntryType.EXPENSE,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString(amount), currency = usd)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    @Test
    fun `bucket produces one entry per day for DAILY interval`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-1", "-40", LocalDate(2026, 1, 2)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 2), CashFlowInterval.DAILY, usd)

        assertEquals(2, result.size)
        assertEquals(Money(BigDecimal.parseString("100"), usd), result[0].inflows)
        assertEquals(Money.zero(usd), result[0].outflows)
        assertEquals(Money(BigDecimal.parseString("100"), usd), result[0].runningBalance)
        assertEquals(Money(BigDecimal.parseString("40"), usd), result[1].outflows)
        assertEquals(Money(BigDecimal.parseString("60"), usd), result[1].runningBalance)
    }

    @Test
    fun `bucket carries opening balance into running balance`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
        val entries = listOf(entry("e1", "acc-1", "50", LocalDate(2026, 1, 1)))

        val result = service.bucket(
            entries,
            LocalDate(2026, 1, 1),
            LocalDate(2026, 1, 1),
            CashFlowInterval.DAILY,
            usd,
            openingBalance = Money(BigDecimal.parseString("1000"), usd),
        )

        assertEquals(Money(BigDecimal.parseString("1050"), usd), result.single().runningBalance)
    }

    @Test
    fun `bucket groups by calendar month for MONTHLY interval`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 15)),
            entry("e2", "acc-1", "-50", LocalDate(2026, 2, 5)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 2, 28), CashFlowInterval.MONTHLY, usd)

        assertEquals(2, result.size)
        assertEquals(LocalDate(2026, 1, 1), result[0].date)
        assertEquals(LocalDate(2026, 2, 1), result[1].date)
        assertEquals(Money(BigDecimal.parseString("50"), usd), result[1].runningBalance)
    }

    @Test
    fun `bucket filters by accountFilter when provided`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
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
        )

        assertEquals(Money(BigDecimal.parseString("100"), usd), result.single().inflows)
    }

    @Test
    fun `getCashFlow delegates to repository`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(entry("e1", "acc-1", "100", LocalDate(2026, 1, 1))))
        val service = CashFlowService(repository)

        val result = service.getCashFlow(LocalDate(2026, 1, 1), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd)

        assertEquals(Money(BigDecimal.parseString("100"), usd), result.single().inflows)
    }

    @Test
    fun `bucket produces correct windows for WEEKLY interval`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
        val entries = listOf(
            entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)),
            entry("e2", "acc-1", "-30", LocalDate(2026, 1, 8)),
        )

        val result = service.bucket(entries, LocalDate(2026, 1, 1), LocalDate(2026, 1, 14), CashFlowInterval.WEEKLY, usd)

        assertEquals(2, result.size)
        assertEquals(LocalDate(2026, 1, 1), result[0].date)
        assertEquals(LocalDate(2026, 1, 8), result[1].date)
        assertEquals(Money(BigDecimal.parseString("100"), usd), result[0].inflows)
        assertEquals(Money(BigDecimal.parseString("30"), result[1].outflows.currency), result[1].outflows)
        assertEquals(Money(BigDecimal.parseString("70"), usd), result[1].runningBalance)
    }

    @Test
    fun `bucket returns emptyList when from is after to`() {
        val service = CashFlowService(FakeLedgerEntryRepository())
        val entries = listOf(entry("e1", "acc-1", "100", LocalDate(2026, 1, 1)))

        val result = service.bucket(entries, LocalDate(2026, 1, 10), LocalDate(2026, 1, 1), CashFlowInterval.DAILY, usd)

        assertTrue(result.isEmpty())
    }
}
