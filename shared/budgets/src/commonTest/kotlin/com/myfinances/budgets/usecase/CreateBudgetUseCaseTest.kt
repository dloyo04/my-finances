package com.myfinances.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.domain.FakeBudgetRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CreateBudgetUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val month = LocalDate(2026, 1, 1)

    @Test
    fun `creates a budget when none exists for the category and month`() = runTest {
        val repository = FakeBudgetRepository()
        val useCase = CreateBudgetUseCase(repository)

        val result = useCase(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))

        assertIs<CreateBudgetUseCase.Result.Created>(result)
        assertEquals("food", result.budget.categoryId)
    }

    @Test
    fun `rejects a duplicate budget for the same category and month`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = CreateBudgetUseCase(repository)

        val result = useCase(id = "b2", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("300"), usd))

        assertEquals(CreateBudgetUseCase.Result.DuplicateBudget, result)
    }

    @Test
    fun `allows the same category to have budgets in different months`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = CreateBudgetUseCase(repository)

        val nextMonth = LocalDate(2026, 2, 1)
        val result = useCase(id = "b2", categoryId = "food", month = nextMonth, limit = Money(BigDecimal.parseString("500"), usd))

        assertIs<CreateBudgetUseCase.Result.Created>(result)
    }

    @Test
    fun `accepts a zero limit as a valid monthly assignment`() = runTest {
        val repository = FakeBudgetRepository()
        val useCase = CreateBudgetUseCase(repository)

        val result = useCase(id = "b1", categoryId = "food", month = month, limit = Money.zero(usd))

        assertIs<CreateBudgetUseCase.Result.Created>(result)
    }

    @Test
    fun `rejects a negative limit`() = runTest {
        val repository = FakeBudgetRepository()
        val useCase = CreateBudgetUseCase(repository)

        val result = useCase(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("-1"), usd))

        assertEquals(CreateBudgetUseCase.Result.InvalidLimit, result)
    }
}
