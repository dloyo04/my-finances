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
import kotlin.test.assertNull

class DeleteBudgetUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val month = LocalDate(2026, 1, 1)

    @Test
    fun `hard-deletes an existing budget`() = runTest {
        val existing = Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("500"), usd))
        val repository = FakeBudgetRepository(listOf(existing))
        val useCase = DeleteBudgetUseCase(repository)

        val result = useCase("b1")

        assertEquals(DeleteBudgetUseCase.Result.Deleted, result)
        assertNull(repository.getById("b1"))
    }

    @Test
    fun `returns BudgetNotFound for an unknown id`() = runTest {
        val repository = FakeBudgetRepository()
        val useCase = DeleteBudgetUseCase(repository)

        val result = useCase("missing")

        assertEquals(DeleteBudgetUseCase.Result.BudgetNotFound, result)
    }
}
