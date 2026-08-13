package com.myfinances.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.domain.FakeBudgetRepository
import com.myfinances.budgets.domain.FakeCategoryRepository
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertTrue

class GetUnbudgetedCategoriesUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val jan = LocalDate(2026, 1, 1)
    private val feb = LocalDate(2026, 2, 1)

    @Test
    fun `a category with an existing budget is excluded`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val categoryRepository = FakeCategoryRepository(listOf(groceries))
        val budgetRepository = FakeBudgetRepository(
            listOf(Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money(BigDecimal.parseString("200"), usd))),
        )
        val useCase = GetUnbudgetedCategoriesUseCase(categoryRepository, budgetRepository)

        val result = useCase(jan)

        assertTrue(result.none { it.id == "groceries" })
    }

    @Test
    fun `a category with a budget only in a different month is included`() = runTest {
        val groceries = Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE)
        val categoryRepository = FakeCategoryRepository(listOf(groceries))
        val budgetRepository = FakeBudgetRepository(
            listOf(Budget(id = "b1", categoryId = "groceries", month = feb, limit = Money(BigDecimal.parseString("200"), usd))),
        )
        val useCase = GetUnbudgetedCategoriesUseCase(categoryRepository, budgetRepository)

        val result = useCase(jan)

        assertTrue(result.any { it.id == "groceries" })
    }

    @Test
    fun `an archived category is excluded regardless of budget state`() = runTest {
        val archived = Category(
            id = "old",
            name = "Old Category",
            kind = CategoryKind.EXPENSE,
            archivedAt = Instant.parse("2025-06-01T00:00:00Z"),
        )
        val categoryRepository = FakeCategoryRepository(listOf(archived))
        val budgetRepository = FakeBudgetRepository()
        val useCase = GetUnbudgetedCategoriesUseCase(categoryRepository, budgetRepository)

        val result = useCase(jan)

        assertTrue(result.none { it.id == "old" })
    }

    @Test
    fun `an income category is excluded from unbudgeted expense targets`() = runTest {
        val salary = Category(id = "salary", name = "Salary", kind = CategoryKind.INCOME)
        val categoryRepository = FakeCategoryRepository(listOf(salary))
        val budgetRepository = FakeBudgetRepository()
        val useCase = GetUnbudgetedCategoriesUseCase(categoryRepository, budgetRepository)

        val result = useCase(jan)

        assertTrue(result.none { it.id == "salary" })
    }
}
