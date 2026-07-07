package com.myfinances.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.FakeSavingsGoalRepository
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ArchiveSavingsGoalUseCaseTest {

    private val usd = CurrencyCode("USD")

    @Test
    fun `archives an existing goal`() = runTest {
        val goal = SavingsGoal(id = "g1", name = "Emergency fund", targetAmount = Money(BigDecimal.parseString("1000"), usd), currentAmount = Money.zero(usd))
        val repository = FakeSavingsGoalRepository(listOf(goal))
        val useCase = ArchiveSavingsGoalUseCase(repository)

        val result = useCase("g1")

        assertEquals(ArchiveSavingsGoalUseCase.Result.Archived, result)
        assertNotNull(repository.getById("g1")?.archivedAt)
    }

    @Test
    fun `returns GoalNotFound for an unknown id`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = ArchiveSavingsGoalUseCase(repository)

        val result = useCase("missing")

        assertEquals(ArchiveSavingsGoalUseCase.Result.GoalNotFound, result)
    }
}
