package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfitAndLossServiceTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val from = LocalDate(2026, 1, 1)
    private val to = LocalDate(2026, 1, 31)

    private fun entry(
        id: String,
        type: EntryType,
        amount: String,
        occurredAt: LocalDate,
        categoryId: String? = null,
        currency: CurrencyCode = usd,
    ) = LedgerEntry(
        id = id,
        entryType = type,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString(amount), currency = currency)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryId = categoryId,
    )

    private fun category(id: String, name: String, parentId: String? = null, kind: CategoryKind = CategoryKind.EXPENSE) =
        Category(id = id, name = name, parentId = parentId, kind = kind)

    @Test
    fun `summarize computes income, expenses, and net`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", EntryType.INCOME, "1000", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.EXPENSE, "-400", LocalDate(2026, 1, 10)),
        )

        val report = service.summarize(entries, emptyList(), from, to, usd)

        assertEquals(Money(BigDecimal.parseString("1000"), usd), report.totalIncome)
        assertEquals(Money(BigDecimal.parseString("400"), usd), report.totalExpenses)
        assertEquals(Money(BigDecimal.parseString("600"), usd), report.net)
    }

    @Test
    fun `summarize rolls up expense amounts from child to parent category`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val categories = listOf(
            category("food", "Food"),
            category("food-groceries", "Groceries", parentId = "food"),
            category("food-restaurants", "Restaurants", parentId = "food"),
        )
        val entries = listOf(
            entry("e1", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 5), categoryId = "food-groceries"),
            entry("e2", EntryType.EXPENSE, "-50", LocalDate(2026, 1, 6), categoryId = "food-restaurants"),
        )

        val report = service.summarize(entries, categories, from, to, usd)

        val foodNode = report.expensesByCategory.single { it.categoryId == "food" }
        assertEquals(Money(BigDecimal.parseString("150"), usd), foodNode.amount)
        assertEquals(2, foodNode.children.size)
        assertEquals(
            Money(BigDecimal.parseString("100"), usd),
            foodNode.children.single { it.categoryId == "food-groceries" }.amount,
        )
    }

    @Test
    fun `summarize separates income categories from expense categories`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val categories = listOf(
            category("salary", "Salary", kind = CategoryKind.INCOME),
            category("food", "Food", kind = CategoryKind.EXPENSE),
        )
        val entries = listOf(
            entry("e1", EntryType.INCOME, "1000", LocalDate(2026, 1, 5), categoryId = "salary"),
            entry("e2", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 5), categoryId = "food"),
        )

        val report = service.summarize(entries, categories, from, to, usd)

        assertEquals(1, report.incomeByCategory.size)
        assertEquals("salary", report.incomeByCategory.single().categoryId)
        assertEquals(1, report.expensesByCategory.size)
        assertEquals("food", report.expensesByCategory.single().categoryId)
    }

    @Test
    fun `compare computes net change and percent between two periods`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val current = service.summarize(
            listOf(entry("e1", EntryType.INCOME, "1100", LocalDate(2026, 2, 5))),
            emptyList(),
            LocalDate(2026, 2, 1),
            LocalDate(2026, 2, 28),
            usd,
        )
        val previous = service.summarize(
            listOf(entry("e2", EntryType.INCOME, "1000", LocalDate(2026, 1, 5))),
            emptyList(),
            from,
            to,
            usd,
        )

        val comparison = service.compare(current, previous)

        assertEquals(Money(BigDecimal.parseString("100"), usd), comparison.netChange)
        assertEquals(BigDecimal.parseString("10.0000"), comparison.netChangePercent)
    }

    @Test
    fun `compare returns null percent when previous net is zero`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val current = service.summarize(listOf(entry("e1", EntryType.INCOME, "100", LocalDate(2026, 1, 5))), emptyList(), from, to, usd)
        val previous = service.summarize(emptyList(), emptyList(), from, to, usd)

        val comparison = service.compare(current, previous)

        assertNull(comparison.netChangePercent)
    }

    @Test
    fun `previousMonthRange returns the immediately preceding calendar month`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())

        val (start, end) = service.previousMonthRange(LocalDate(2026, 3, 15))

        assertEquals(LocalDate(2026, 2, 1), start)
        assertEquals(LocalDate(2026, 2, 28), end)
    }

    @Test
    fun `previousYearRange shifts both bounds back one year`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())

        val (start, end) = service.previousYearRange(LocalDate(2026, 1, 1), LocalDate(2026, 1, 31))

        assertEquals(LocalDate(2025, 1, 1), start)
        assertEquals(LocalDate(2025, 1, 31), end)
    }

    @Test
    fun `getProfitAndLoss delegates to repositories`() = runTest {
        val ledgerEntryRepository = FakeLedgerEntryRepository(listOf(entry("e1", EntryType.INCOME, "500", LocalDate(2026, 1, 5))))
        val service = ProfitAndLossService(ledgerEntryRepository, FakeCategoryRepository(), FakeExchangeRateQuoteRepository())

        val report = service.getProfitAndLoss(from, to, usd, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("500"), usd), report.totalIncome)
    }

    @Test
    fun `summarize converts entries in another currency into the reporting currency`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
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
            entry("e1", EntryType.INCOME, "1000", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.INCOME, "50000", LocalDate(2026, 1, 6), currency = ves), // -> 1000 USD
        )

        val report = service.summarize(entries, emptyList(), from, to, usd, quotes, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("2000"), usd), report.totalIncome)
        assertTrue(report.skippedEntryIds.isEmpty())
    }

    @Test
    fun `summarize excludes entries with no available rate and records their id`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository(), FakeExchangeRateQuoteRepository())
        val entries = listOf(
            entry("e1", EntryType.INCOME, "1000", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.INCOME, "50000", LocalDate(2026, 1, 6), currency = ves), // no quote supplied
        )

        val report = service.summarize(entries, emptyList(), from, to, usd, quotes = emptyList(), sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("1000"), usd), report.totalIncome)
        assertEquals(listOf("e2"), report.skippedEntryIds)
    }
}
