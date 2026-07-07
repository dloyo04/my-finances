package com.myfinances.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.domain.FakeBudgetRepository
import com.myfinances.budgets.domain.FakeCategoryRepository
import com.myfinances.budgets.domain.FakeLedgerEntryRepository
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CalculateBudgetSpentUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val month = LocalDate(2026, 1, 1)

    private fun expenseEntry(id: String, amount: String, occurredAt: LocalDate, categoryId: String) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString(amount), currency = usd)),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryId = categoryId,
    )

    @Test
    fun `sums postings for the budget's category and month`() = runTest {
        val budget = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val budgetRepository = FakeBudgetRepository(listOf(budget))
        val categoryRepository = FakeCategoryRepository(listOf(Category(id = "food", name = "Food", kind = CategoryKind.EXPENSE)))
        val ledgerEntryRepository = FakeLedgerEntryRepository(
            listOf(
                expenseEntry("e1", "-100", LocalDate(2026, 1, 5), "food"),
                expenseEntry("e2", "-50", LocalDate(2026, 1, 10), "food"),
                // Outside the budget's month — must be excluded.
                expenseEntry("e3", "-999", LocalDate(2026, 2, 1), "food"),
            ),
        )
        val profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository)
        val useCase = CalculateBudgetSpentUseCase(budgetRepository, profitAndLossService)

        val result = useCase("b1")

        assertIs<CalculateBudgetSpentUseCase.Result.Calculated>(result)
        assertEquals(Money(BigDecimal.parseString("150"), usd), result.progress.spent)
        assertEquals(Money(BigDecimal.parseString("350"), usd), result.progress.remaining)
    }

    @Test
    fun `rolls up spend from a child category into the budgeted parent category`() = runTest {
        val budget = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val budgetRepository = FakeBudgetRepository(listOf(budget))
        val categoryRepository = FakeCategoryRepository(
            listOf(
                Category(id = "food", name = "Food", kind = CategoryKind.EXPENSE),
                Category(id = "food-groceries", name = "Groceries", parentId = "food", kind = CategoryKind.EXPENSE),
            ),
        )
        val ledgerEntryRepository = FakeLedgerEntryRepository(
            listOf(expenseEntry("e1", "-80", LocalDate(2026, 1, 5), "food-groceries")),
        )
        val profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository)
        val useCase = CalculateBudgetSpentUseCase(budgetRepository, profitAndLossService)

        val result = useCase("b1")

        assertIs<CalculateBudgetSpentUseCase.Result.Calculated>(result)
        assertEquals(Money(BigDecimal.parseString("80"), usd), result.progress.spent)
    }

    @Test
    fun `returns zero spent when the category has no matching entries`() = runTest {
        val budget = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val budgetRepository = FakeBudgetRepository(listOf(budget))
        val profitAndLossService = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val useCase = CalculateBudgetSpentUseCase(budgetRepository, profitAndLossService)

        val result = useCase("b1")

        assertIs<CalculateBudgetSpentUseCase.Result.Calculated>(result)
        assertEquals(Money.zero(usd), result.progress.spent)
    }

    @Test
    fun `returns BudgetNotFound for an unknown id`() = runTest {
        val profitAndLossService = ProfitAndLossService(FakeLedgerEntryRepository(), FakeCategoryRepository())
        val useCase = CalculateBudgetSpentUseCase(FakeBudgetRepository(), profitAndLossService)

        val result = useCase("missing")

        assertEquals(CalculateBudgetSpentUseCase.Result.BudgetNotFound, result)
    }
}
