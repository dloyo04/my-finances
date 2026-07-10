package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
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
    private val from = LocalDate(2026, 1, 1)
    private val to = LocalDate(2026, 1, 31)

    private fun entry(id: String, type: EntryType, amount: String, occurredAt: LocalDate, categoryId: String? = null) = LedgerEntry(
        id = id,
        entryType = type,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString(amount), currency = usd)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryId = categoryId,
    )

    private fun category(id: String, name: String, parentId: String? = null, kind: CategoryKind = CategoryKind.EXPENSE) =
        Category(id = id, name = name, parentId = parentId, kind = kind)

    private fun splitEntry(
        id: String,
        type: EntryType,
        amount: String,
        occurredAt: LocalDate,
        allocations: List<CategoryAllocation>,
    ) = LedgerEntry(
        id = id,
        entryType = type,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString(amount), currency = usd)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryAllocations = allocations,
    )

    @Test
    fun `summarize computes income, expenses, and net`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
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
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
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
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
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
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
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
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val current = service.summarize(listOf(entry("e1", EntryType.INCOME, "100", LocalDate(2026, 1, 5))), emptyList(), from, to, usd)
        val previous = service.summarize(emptyList(), emptyList(), from, to, usd)

        val comparison = service.compare(current, previous)

        assertNull(comparison.netChangePercent)
    }

    @Test
    fun `previousMonthRange returns the immediately preceding calendar month`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())

        val (start, end) = service.previousMonthRange(LocalDate(2026, 3, 15))

        assertEquals(LocalDate(2026, 2, 1), start)
        assertEquals(LocalDate(2026, 2, 28), end)
    }

    @Test
    fun `previousYearRange shifts both bounds back one year`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())

        val (start, end) = service.previousYearRange(LocalDate(2026, 1, 1), LocalDate(2026, 1, 31))

        assertEquals(LocalDate(2025, 1, 1), start)
        assertEquals(LocalDate(2025, 1, 31), end)
    }

    @Test
    fun `getProfitAndLoss delegates to repositories`() = runTest {
        val ledgerEntryRepository = FakeLedgerEntryRepository(listOf(entry("e1", EntryType.INCOME, "500", LocalDate(2026, 1, 5))))
        val service = ProfitAndLossService(ledgerEntryRepository, FakeCategoryRepository())

        val report = service.getProfitAndLoss(from, to, usd)

        assertEquals(Money(BigDecimal.parseString("500"), usd), report.totalIncome)
    }

    @Test
    fun `previousYearRange clamps Feb 29 to Feb 28 in non-leap year`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val (start, end) = service.previousYearRange(LocalDate(2024, 2, 29), LocalDate(2024, 2, 29))
        assertEquals(LocalDate(2023, 2, 28), start)
        assertEquals(LocalDate(2023, 2, 28), end)
    }

    @Test
    fun `category with kind BOTH appears in both income and expense breakdowns`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val cat = category("cat-both", "Both", kind = CategoryKind.BOTH)
        val entries = listOf(
            entry("e1", EntryType.INCOME, "100", LocalDate(2026, 1, 5), "cat-both"),
            entry("e2", EntryType.EXPENSE, "-50", LocalDate(2026, 1, 10), "cat-both"),
        )
        val report = service.summarize(entries, listOf(cat), from, to, usd)

        val incomeBreakdown = report.incomeByCategory.singleOrNull { it.categoryId == "cat-both" }
        val expenseBreakdown = report.expensesByCategory.singleOrNull { it.categoryId == "cat-both" }

        assertEquals(Money(BigDecimal.parseString("100"), usd), incomeBreakdown?.amount)
        assertEquals(Money(BigDecimal.parseString("50"), usd), expenseBreakdown?.amount)
    }

    @Test
    fun `entries without categoryId contribute to totals but not to category breakdown`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val entries = listOf(
            entry("e1", EntryType.INCOME, "100", LocalDate(2026, 1, 5), null),
            entry("e2", EntryType.EXPENSE, "-50", LocalDate(2026, 1, 10), null),
        )
        val report = service.summarize(entries, emptyList(), from, to, usd)

        assertEquals(Money(BigDecimal.parseString("100"), usd), report.totalIncome)
        assertEquals(Money(BigDecimal.parseString("50"), usd), report.totalExpenses)
        assertTrue(report.incomeByCategory.isEmpty())
        assertTrue(report.expensesByCategory.isEmpty())
    }

    @Test
    fun `split expense emits one breakdown pair per allocation instead of one combined pair`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val categories = listOf(category("groceries", "Groceries"), category("household", "Household"))
        val entries = listOf(
            splitEntry(
                "e1",
                EntryType.EXPENSE,
                "-100",
                LocalDate(2026, 1, 5),
                listOf(
                    CategoryAllocation("groceries", Money(BigDecimal.parseString("60"), usd)),
                    CategoryAllocation("household", Money(BigDecimal.parseString("40"), usd)),
                ),
            ),
        )

        val report = service.summarize(entries, categories, from, to, usd)

        assertEquals(Money(BigDecimal.parseString("60"), usd), report.expensesByCategory.single { it.categoryId == "groceries" }.amount)
        assertEquals(Money(BigDecimal.parseString("40"), usd), report.expensesByCategory.single { it.categoryId == "household" }.amount)
    }

    @Test
    fun `split income emits one breakdown pair per allocation with the correct sign`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val categories = listOf(
            category("salary", "Salary", kind = CategoryKind.INCOME),
            category("bonus", "Bonus", kind = CategoryKind.INCOME),
        )
        val entries = listOf(
            splitEntry(
                "e1",
                EntryType.INCOME,
                "1000",
                LocalDate(2026, 1, 5),
                listOf(
                    CategoryAllocation("salary", Money(BigDecimal.parseString("800"), usd)),
                    CategoryAllocation("bonus", Money(BigDecimal.parseString("200"), usd)),
                ),
            ),
        )

        val report = service.summarize(entries, categories, from, to, usd)

        assertEquals(Money(BigDecimal.parseString("800"), usd), report.incomeByCategory.single { it.categoryId == "salary" }.amount)
        assertEquals(Money(BigDecimal.parseString("200"), usd), report.incomeByCategory.single { it.categoryId == "bonus" }.amount)
    }

    @Test
    fun `non-split entries keep the existing single-category breakdown behavior`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val categories = listOf(category("food", "Food"))
        val entries = listOf(entry("e1", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 5), categoryId = "food"))

        val report = service.summarize(entries, categories, from, to, usd)

        assertEquals(Money(BigDecimal.parseString("100"), usd), report.expensesByCategory.single { it.categoryId == "food" }.amount)
    }

    @Test
    fun `debt-marked entry is excluded from profit and loss by default (QW-S4)`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val debtEntry = entry("e1", EntryType.EXPENSE, "-300", LocalDate(2026, 1, 5)).copy(
            debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null),
        )
        val normalEntry = entry("e2", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 10))

        val report = service.summarize(listOf(debtEntry, normalEntry), emptyList(), from, to, usd)

        assertEquals(Money(BigDecimal.parseString("100"), usd), report.totalExpenses)
    }

    @Test
    fun `debt-marked entry is included under ONLY_DEBT and ALL (QW-S5)`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val debtEntry = entry("e1", EntryType.EXPENSE, "-300", LocalDate(2026, 1, 5)).copy(
            debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null),
        )
        val normalEntry = entry("e2", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 10))
        val entries = listOf(debtEntry, normalEntry)

        val onlyDebt = service.summarize(entries, emptyList(), from, to, usd, debtFilter = DebtFilter.ONLY_DEBT)
        assertEquals(Money(BigDecimal.parseString("300"), usd), onlyDebt.totalExpenses)

        val all = service.summarize(entries, emptyList(), from, to, usd, debtFilter = DebtFilter.ALL)
        assertEquals(Money(BigDecimal.parseString("400"), usd), all.totalExpenses)
    }

    @Test
    fun `null debtInfo entry is always included except under ONLY_DEBT (QW-S6)`() {
        val service = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val normalEntry = entry("e1", EntryType.EXPENSE, "-100", LocalDate(2026, 1, 5))

        val excludeDebt = service.summarize(listOf(normalEntry), emptyList(), from, to, usd, debtFilter = DebtFilter.EXCLUDE_DEBT)
        assertEquals(Money(BigDecimal.parseString("100"), usd), excludeDebt.totalExpenses)

        val all = service.summarize(listOf(normalEntry), emptyList(), from, to, usd, debtFilter = DebtFilter.ALL)
        assertEquals(Money(BigDecimal.parseString("100"), usd), all.totalExpenses)

        val onlyDebt = service.summarize(listOf(normalEntry), emptyList(), from, to, usd, debtFilter = DebtFilter.ONLY_DEBT)
        assertEquals(Money.zero(usd), onlyDebt.totalExpenses)
    }
}
