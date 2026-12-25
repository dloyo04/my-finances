package com.nomoney.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.FakeGoalContributionRepository
import com.nomoney.goals.domain.FakeSavingsGoalRepository
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RecordGoalContributionUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun manualGoal() = SavingsGoal(id = "g1", name = "Emergency fund", targetAmount = Money(BigDecimal.parseString("1000"), usd), currentAmount = Money.zero(usd))
    private fun linkedGoal() = SavingsGoal(id = "g2", name = "Car", targetAmount = Money(BigDecimal.parseString("5000"), usd), currentAmount = Money.zero(usd), accountId = "acc-1")

    @Test
    fun `records a contribution for a manual goal`() = runTest {
        val goalRepository = FakeSavingsGoalRepository(listOf(manualGoal()))
        val contributionRepository = FakeGoalContributionRepository()
        val useCase = RecordGoalContributionUseCase(goalRepository, contributionRepository)

        val result = useCase(
            id = "c1",
            goalId = "g1",
            delta = Money(BigDecimal.parseString("100"), usd),
            createdAt = Clock.System.now(),
        )

        assertIs<RecordGoalContributionUseCase.Result.Recorded>(result)
    }

    @Test
    fun `rejects a contribution in a different currency without storing it`() = runTest {
        val repository = FakeGoalContributionRepository()
        val useCase = RecordGoalContributionUseCase(FakeSavingsGoalRepository(listOf(manualGoal())), repository)
        val result = useCase(id = "bad", goalId = "g1", delta = Money(BigDecimal.parseString("10"), CurrencyCode("VES")), createdAt = Clock.System.now())
        assertEquals(RecordGoalContributionUseCase.Result.CurrencyMismatch, result)
        assertEquals(emptyList(), repository.getForGoal("g1").first())
    }

    @Test
    fun `rejects a contribution for an unknown goal`() = runTest {
        val useCase = RecordGoalContributionUseCase(FakeSavingsGoalRepository(), FakeGoalContributionRepository())

        val result = useCase(id = "c1", goalId = "missing", delta = Money(BigDecimal.parseString("100"), usd), createdAt = Clock.System.now())

        assertEquals(RecordGoalContributionUseCase.Result.GoalNotFound, result)
    }

    @Test
    fun `rejects a contribution for a linked goal`() = runTest {
        val goalRepository = FakeSavingsGoalRepository(listOf(linkedGoal()))
        val useCase = RecordGoalContributionUseCase(goalRepository, FakeGoalContributionRepository())

        val result = useCase(id = "c1", goalId = "g2", delta = Money(BigDecimal.parseString("100"), usd), createdAt = Clock.System.now())

        assertEquals(RecordGoalContributionUseCase.Result.LinkedGoal, result)
    }

    @Test
    fun `rejects a zero delta`() = runTest {
        val goalRepository = FakeSavingsGoalRepository(listOf(manualGoal()))
        val useCase = RecordGoalContributionUseCase(goalRepository, FakeGoalContributionRepository())

        val result = useCase(id = "c1", goalId = "g1", delta = Money.zero(usd), createdAt = Clock.System.now())

        assertEquals(RecordGoalContributionUseCase.Result.InvalidDelta, result)
    }

    @Test
    fun `rejects a contribution for an archived goal`() = runTest {
        val goalRepository = FakeSavingsGoalRepository(listOf(manualGoal()))
        goalRepository.archive("g1")
        val useCase = RecordGoalContributionUseCase(goalRepository, FakeGoalContributionRepository())

        val result = useCase(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("50"), usd), createdAt = Clock.System.now())

        assertEquals(RecordGoalContributionUseCase.Result.ArchivedGoal, result)
    }
}
