package com.nomoney.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.domain.Budget
import com.nomoney.budgets.domain.BudgetStatus
import com.nomoney.budgets.domain.FakeAccountRepository
import com.nomoney.budgets.domain.FakeBudgetRepository
import com.nomoney.budgets.domain.FakeCategoryRepository
import com.nomoney.budgets.domain.FakeLedgerEntryRepository
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GetBudgetMonthViewUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val jan = LocalDate(2026, 1, 1)
    private val feb = LocalDate(2026, 2, 1)

    private fun expense(id: String, categoryId: String, amount: String, occurredAt: LocalDate) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-$amount"), currency = usd),
        ),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryId = categoryId,
    )

    private fun useCase(
        budgets: List<Budget> = emptyList(),
        categories: List<Category> = emptyList(),
        entries: List<LedgerEntry> = emptyList(),
    ): GetBudgetMonthViewUseCase {
        val budgetRepository = FakeBudgetRepository(budgets)
        val categoryRepository = FakeCategoryRepository(categories)
        val ledgerEntryRepository = FakeLedgerEntryRepository(entries)
        val accountRepository = FakeAccountRepository()
        val profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository)
        val calculateAvailableToBudget = CalculateAvailableToBudgetUseCase(
            budgetRepository = budgetRepository,
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            profitAndLossService = profitAndLossService,
        )
        return GetBudgetMonthViewUseCase(
            budgetRepository = budgetRepository,
            categoryRepository = categoryRepository,
            calculateAvailableToBudgetUseCase = calculateAvailableToBudget,
        )
    }

    @Test
    fun `foreign budget row uses its own currency spending`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budget = Budget("b1", "groceries", jan, Money(BigDecimal.parseString("100"), usd))
        val view = useCase(listOf(budget), listOf(groceries), listOf(expense("e1", "groceries", "95", jan)))
            .invoke(jan, CurrencyCode("VES"))
        assertTrue(view.excludesOtherCurrencies)
        assertEquals(Money(BigDecimal.parseString("95"), usd), view.rows.single().spent)
        assertEquals(BudgetStatus.Warn, view.rows.single().status)
        assertEquals(CurrencyCode("VES"), view.readyToAssign.currency)
    }

    @Test
    fun `month with assigned budgets returns one row per budget`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val transport = Category(id = "transport", name = "Transport", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money(BigDecimal.parseString("200"), usd)),
            Budget(id = "b2", categoryId = "transport", month = jan, limit = Money(BigDecimal.parseString("100"), usd)),
        )
        val view = useCase(budgets = budgets, categories = listOf(groceries, transport)).invoke(jan)

        assertEquals(2, view.rows.size)
    }

    @Test
    fun `month with no budgets returns an empty list`() = runTest {
        val view = useCase().invoke(feb)

        assertTrue(view.rows.isEmpty())
    }

    @Test
    fun `a budget from a different month is excluded`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = feb, limit = Money(BigDecimal.parseString("200"), usd)),
        )
        val view = useCase(budgets = budgets, categories = listOf(groceries)).invoke(jan)

        assertTrue(view.rows.isEmpty())
    }

    @Test
    fun `a row for an archived category still renders`() = runTest {
        val archived = Category(id = "old", name = "Old", kind = CategoryKind.EXPENSE, archivedAt = Instant.parse("2025-06-01T00:00:00Z"))
        val budgets = listOf(
            Budget(id = "b1", categoryId = "old", month = jan, limit = Money(BigDecimal.parseString("50"), usd)),
        )
        val view = useCase(budgets = budgets, categories = listOf(archived)).invoke(jan)

        val row = view.rows.single()
        assertTrue(row.isCategoryArchived)
    }

    @Test
    fun `a row past ninety percent spent is warned`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money(BigDecimal.parseString("100"), usd)),
        )
        val entries = listOf(expense("e1", "groceries", "95", LocalDate(2026, 1, 5)))
        val view = useCase(budgets = budgets, categories = listOf(groceries), entries = entries).invoke(jan)

        assertEquals(BudgetStatus.Warn, view.rows.single().status)
    }

    @Test
    fun `a row spent past its limit is over`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money(BigDecimal.parseString("100"), usd)),
        )
        val entries = listOf(expense("e1", "groceries", "150", LocalDate(2026, 1, 5)))
        val view = useCase(budgets = budgets, categories = listOf(groceries), entries = entries).invoke(jan)

        assertEquals(BudgetStatus.Over, view.rows.single().status)
    }

    @Test
    fun `a zero limit budget with no spend stays ok`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money.zero(usd)),
        )
        val view = useCase(budgets = budgets, categories = listOf(groceries)).invoke(jan)

        val row = view.rows.single()
        assertEquals(BudgetStatus.Ok, row.status)
        assertEquals(0, row.percentSpent.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun `a zero limit budget with any spend is over`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val budgets = listOf(
            Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money.zero(usd)),
        )
        val entries = listOf(expense("e1", "groceries", "10", LocalDate(2026, 1, 5)))
        val view = useCase(budgets = budgets, categories = listOf(groceries), entries = entries).invoke(jan)

        assertEquals(BudgetStatus.Over, view.rows.single().status)
    }
}
