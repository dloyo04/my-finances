package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class DashboardHomeServiceTest {

    private val usd = CurrencyCode("USD")
    private val from = LocalDate(2026, 1, 1)
    private val to = LocalDate(2026, 1, 31)

    private val service = DashboardHomeService()

    private fun summary(totalIncome: String, totalExpenses: String) = DashboardSummary(
        from = from,
        to = to,
        reportingCurrency = usd,
        totalIncome = Money(BigDecimal.parseString(totalIncome), usd),
        totalExpenses = Money(BigDecimal.parseString(totalExpenses), usd),
        netSavings = Money(BigDecimal.parseString(totalIncome), usd) - Money(BigDecimal.parseString(totalExpenses), usd),
        accountBalances = emptyList(),
        totalBalance = Money.zero(usd),
        cashFlow = Money.zero(usd),
    )

    private fun categoryBreakdown(id: String, name: String, amount: String) = CategoryBreakdownEntry(
        categoryId = id,
        categoryName = name,
        amount = Money(BigDecimal.parseString(amount), usd),
        children = emptyList(),
    )

    private fun profitAndLoss(expensesByCategory: List<CategoryBreakdownEntry>) = ProfitAndLossReport(
        from = from,
        to = to,
        totalIncome = Money.zero(usd),
        totalExpenses = expensesByCategory.fold(Money.zero(usd)) { acc, entry -> acc + entry.amount },
        net = Money.zero(usd),
        incomeByCategory = emptyList(),
        expensesByCategory = expensesByCategory,
    )

    private fun entry(id: String, occurredAt: String) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-10"), currency = usd),
        ),
        occurredAt = Instant.parse(occurredAt),
        recordedAt = Instant.parse(occurredAt),
    )

    private fun transferEntry(id: String, occurredAt: String, postings: List<Posting>) = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = postings,
        occurredAt = Instant.parse(occurredAt),
        recordedAt = Instant.parse(occurredAt),
    )

    @Test
    fun `4 distinct categories are all returned by name with no Otros entry`() {
        val breakdown = listOf(
            categoryBreakdown("c1", "Groceries", "400"),
            categoryBreakdown("c2", "Rent", "300"),
            categoryBreakdown("c3", "Transport", "200"),
            categoryBreakdown("c4", "Fun", "100"),
        )

        val home = service.build(summary("0", "1000"), profitAndLoss(breakdown), emptyList())

        assertEquals(4, home.categoryShares.size)
        assertTrue(home.categoryShares.none { it.categoryId == null })
    }

    @Test
    fun `9 distinct categories collapse the smallest 4 into one Otros bucket`() {
        val breakdown = (1..9).map { categoryBreakdown("c$it", "Category $it", (1000 - it * 10).toString()) }

        val home = service.build(summary("0", "5490"), profitAndLoss(breakdown), emptyList())

        assertEquals(6, home.categoryShares.size)
        val otros = home.categoryShares.last()
        assertNull(otros.categoryId)
        assertEquals("Otros", otros.categoryName)
        assertEquals(Money(BigDecimal.parseString("3700"), usd), otros.amount)
    }

    @Test
    fun `category shares always sum to exactly 100`() {
        val breakdown = (1..9).map { categoryBreakdown("c$it", "Category $it", (1000 - it * 37).toString()) }

        val home = service.build(summary("0", "1000"), profitAndLoss(breakdown), emptyList())

        val total = home.categoryShares.fold(BigDecimal.ZERO) { acc, share -> acc.add(share.sharePercent) }
        assertEquals(0, total.compareTo(BigDecimal.fromInt(100)))
    }

    @Test
    fun `recent entries return at most 5 most-recent-first`() {
        val entries = (1..12).map { entry("e$it", "2026-01-${it.toString().padStart(2, '0')}T00:00:00Z") }

        val home = service.build(summary("0", "0"), profitAndLoss(emptyList()), entries)

        assertEquals(5, home.recentEntries.size)
        assertEquals(listOf("e12", "e11", "e10", "e9", "e8"), home.recentEntries.map { it.id })
    }

    @Test
    fun `recent entries are never padded when fewer than 5 exist`() {
        val entries = listOf(
            entry("e1", "2026-01-05T00:00:00Z"),
            entry("e2", "2026-01-06T00:00:00Z"),
        )

        val home = service.build(summary("0", "0"), profitAndLoss(emptyList()), entries)

        assertEquals(2, home.recentEntries.size)
    }

    @Test
    fun `hasNoEntries is true when the ledger has zero entries`() {
        val home = service.build(summary("0", "0"), profitAndLoss(emptyList()), emptyList())

        assertTrue(home.hasNoEntries)
    }

    @Test
    fun `hasNoEntries is false when at least one entry exists`() {
        val home = service.build(
            summary("0", "0"),
            profitAndLoss(emptyList()),
            listOf(entry("e1", "2026-01-05T00:00:00Z")),
        )

        assertTrue(!home.hasNoEntries)
    }

    @Test
    fun `incomeShare is null when total flow is zero`() {
        val home = service.build(summary("0", "0"), profitAndLoss(emptyList()), emptyList())

        assertNull(home.incomeShare)
    }

    @Test
    fun `incomeShare reflects income's fraction of total flow`() {
        val home = service.build(summary("300", "700"), profitAndLoss(emptyList()), emptyList())

        assertEquals(0, home.incomeShare!!.compareTo(BigDecimal.parseString("0.3")))
    }

    @Test
    fun `recent entry for a transfer shows the debit leg regardless of posting order`() {
        val creditListedFirst = transferEntry(
            "t1",
            "2026-01-10T00:00:00Z",
            postings = listOf(
                Posting(id = "t1-credit", ledgerEntryId = "t1", accountId = "savings", amount = BigDecimal.parseString("100"), currency = usd),
                Posting(id = "t1-debit", ledgerEntryId = "t1", accountId = "checking", amount = BigDecimal.parseString("-100"), currency = usd),
            ),
        )

        val home = service.build(summary("0", "0"), profitAndLoss(emptyList()), listOf(creditListedFirst))

        assertEquals(0, home.recentEntries.single().amount.amount.compareTo(BigDecimal.parseString("-100")))
    }
}
