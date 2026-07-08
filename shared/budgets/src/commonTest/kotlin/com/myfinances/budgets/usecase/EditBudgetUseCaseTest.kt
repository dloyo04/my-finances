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

class EditBudgetUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val month = LocalDate(2026, 1, 1)

    @Test
    fun `updates the limit of an existing budget`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = EditBudgetUseCase(repository)

        val result = useCase(budgetId = "b1", newLimit = Money(BigDecimal.parseString("700"), usd))

        assertEquals(EditBudgetUseCase.Result.Updated, result)
        assertEquals(Money(BigDecimal.parseString("700"), usd), repository.getById("b1")?.limit)
    }

    @Test
    fun `returns BudgetNotFound for an unknown id`() = runTest {
        val repository = FakeBudgetRepository()
        val useCase = EditBudgetUseCase(repository)

        val result = useCase(budgetId = "missing", newLimit = Money(BigDecimal.parseString("100"), usd))

        assertEquals(EditBudgetUseCase.Result.BudgetNotFound, result)
    }

    @Test
    fun `accepts a zero new limit as a valid monthly assignment`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = EditBudgetUseCase(repository)

        val result = useCase(budgetId = "b1", newLimit = Money.zero(usd))

        assertEquals(EditBudgetUseCase.Result.Updated, result)
        assertEquals(Money.zero(usd), repository.getById("b1")?.limit)
    }

    @Test
    fun `rejects a negative new limit`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = EditBudgetUseCase(repository)

        val result = useCase(budgetId = "b1", newLimit = Money(BigDecimal.parseString("-1"), usd))

        assertEquals(EditBudgetUseCase.Result.InvalidLimit, result)
    }
}
