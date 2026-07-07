package com.myfinances.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.FakeSavingsGoalRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CreateSavingsGoalUseCaseTest {

    private val usd = CurrencyCode("USD")

    @Test
    fun `creates a goal with a valid name and target`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository)

        val result = useCase(
            id = "g1",
            name = "Emergency fund",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
        )

        assertIs<CreateSavingsGoalUseCase.Result.Created>(result)
        assertEquals("Emergency fund", result.goal.name)
    }

    @Test
    fun `rejects a blank name`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository)

        val result = useCase(
            id = "g1",
            name = "   ",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
        )

        assertEquals(CreateSavingsGoalUseCase.Result.BlankName, result)
    }

    @Test
    fun `rejects a non-positive target amount`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository)

        val result = useCase(
            id = "g1",
            name = "Emergency fund",
            targetAmount = Money.zero(usd),
            currentAmount = Money.zero(usd),
        )

        assertEquals(CreateSavingsGoalUseCase.Result.InvalidTargetAmount, result)
    }
}
