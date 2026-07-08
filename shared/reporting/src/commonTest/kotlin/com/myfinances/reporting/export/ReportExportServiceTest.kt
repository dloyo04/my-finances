package com.myfinances.reporting.export

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.AccountBalance
import com.myfinances.reporting.domain.CashFlowEntry
import com.myfinances.reporting.domain.CategoryBreakdownEntry
import com.myfinances.reporting.domain.ProfitAndLossReport
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportExportServiceTest {

    private val usd = CurrencyCode("USD")
    private val exportService = ReportExportService()

    @Test
    fun `exportEntriesToCsv writes header and one row per posting`() {
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.INCOME,
            postings = listOf(Posting(id = "p1", ledgerEntryId = "e1", accountId = "acc-1", amount = BigDecimal.parseString("1000"), currency = usd)),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            payee = "Employer",
        )

        val csv = exportService.exportEntriesToCsv(listOf(entry))

        val lines = csv.trim().split("\r\n")
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("entryId,occurredAt"))
        assertTrue(lines[1].contains("Employer"))
        assertTrue(lines[1].contains("1000.00"))
    }

    @Test
    fun `exportEntriesToCsv leaves the category column blank for a split entry`() {
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.EXPENSE,
            postings = listOf(Posting(id = "p1", ledgerEntryId = "e1", accountId = "acc-1", amount = BigDecimal.parseString("-100"), currency = usd)),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryAllocations = listOf(
                CategoryAllocation("groceries", Money(BigDecimal.parseString("60"), usd)),
                CategoryAllocation("household", Money(BigDecimal.parseString("40"), usd)),
            ),
        )

        val csv = exportService.exportEntriesToCsv(listOf(entry))

        val columns = csv.trim().split("\r\n")[1].split(",")
        assertEquals(8, columns.size)
        assertEquals("", columns[4]) // categoryId column: blank, not the entry's null categoryId crashing the export
    }

    @Test
    fun `exportBalancesToCsv formats money using the currency's decimal places`() {
        val balances = listOf(AccountBalance("acc-1", "Checking", Money(BigDecimal.parseString("1234.5"), usd)))

        val csv = exportService.exportBalancesToCsv(balances)

        assertTrue(csv.contains("1234.50"))
    }

    @Test
    fun `exportProfitAndLossToCsv flattens category breakdown`() {
        val report = ProfitAndLossReport(
            from = LocalDate(2026, 1, 1),
            to = LocalDate(2026, 1, 31),
            totalIncome = Money(BigDecimal.parseString("1000"), usd),
            totalExpenses = Money(BigDecimal.parseString("400"), usd),
            net = Money(BigDecimal.parseString("600"), usd),
            incomeByCategory = emptyList(),
            expensesByCategory = listOf(
                CategoryBreakdownEntry(
                    "food",
                    "Food",
                    Money(BigDecimal.parseString("150"), usd),
                    listOf(CategoryBreakdownEntry("food-groceries", "Groceries", Money(BigDecimal.parseString("100"), usd), emptyList())),
                ),
            ),
        )

        val csv = exportService.exportProfitAndLossToCsv(report)

        assertTrue(csv.contains("TOTAL_INCOME"))
        assertTrue(csv.contains("food,Food,150.00"))
        assertTrue(csv.contains("food-groceries,Groceries,100.00"))
    }

    @Test
    fun `exportCashFlowToCsv writes one row per bucket`() {
        val entries = listOf(
            CashFlowEntry(
                date = LocalDate(2026, 1, 1),
                inflows = Money(BigDecimal.parseString("100"), usd),
                outflows = Money.zero(usd),
                netChange = Money(BigDecimal.parseString("100"), usd),
                runningBalance = Money(BigDecimal.parseString("100"), usd),
            ),
        )

        val csv = exportService.exportCashFlowToCsv(entries)

        val lines = csv.trim().split("\r\n")
        assertEquals(2, lines.size)
        assertTrue(lines[1].startsWith("2026-01-01,100.00,0.00,100.00,100.00"))
    }

    @Test
    fun `csv cells containing commas are quoted`() {
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.INCOME,
            postings = listOf(Posting(id = "p1", ledgerEntryId = "e1", accountId = "acc-1", amount = BigDecimal.parseString("100"), currency = usd)),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            payee = "Smith, Jane",
        )

        val csv = exportService.exportEntriesToCsv(listOf(entry))

        assertTrue(csv.contains("\"Smith, Jane\""))
    }
}
