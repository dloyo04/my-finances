package com.myfinances.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.FakeSavingsGoalRepository
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EditSavingsGoalUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun existingGoal() = SavingsGoal(
        id = "g1",
        name = "Emergency fund",
        targetAmount = Money(BigDecimal.parseString("1000"), usd),
        currentAmount = Money.zero(usd),
    )

    @Test
    fun `updates name and target of an existing goal`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val useCase = EditSavingsGoalUseCase(repository)

        val result = useCase(
            goalId = "g1",
            name = "Vacation fund",
            targetAmount = Money(BigDecimal.parseString("2000"), usd),
            targetDate = null,
            accountId = null,
        )

        assertEquals(EditSavingsGoalUseCase.Result.Updated, result)
        assertEquals("Vacation fund", repository.getById("g1")?.name)
    }

    @Test
    fun `returns GoalNotFound for an unknown id`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = EditSavingsGoalUseCase(repository)

        val result = useCase(
            goalId = "missing",
            name = "Vacation fund",
            targetAmount = Money(BigDecimal.parseString("2000"), usd),
            targetDate = null,
            accountId = null,
        )

        assertEquals(EditSavingsGoalUseCase.Result.GoalNotFound, result)
    }

    @Test
    fun `rejects a blank name`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val useCase = EditSavingsGoalUseCase(repository)

        val result = useCase(goalId = "g1", name = "", targetAmount = Money(BigDecimal.parseString("2000"), usd), targetDate = null, accountId = null)

        assertEquals(EditSavingsGoalUseCase.Result.BlankName, result)
    }
}
