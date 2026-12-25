package com.nomoney.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.FakeAccountRepository
import com.nomoney.goals.domain.FakeGoalContributionRepository
import com.nomoney.goals.domain.FakeLedgerEntryRepository
import com.nomoney.goals.domain.FakeSavingsGoalRepository
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.time.Clock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertIs

class GetGoalProjectionUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val today = LocalDate(2026, 8, 13)

    private fun useCase(
        goals: List<SavingsGoal> = emptyList(),
        contributions: List<GoalContribution> = emptyList(),
    ): GetGoalProjectionUseCase {
        val goalRepository = FakeSavingsGoalRepository(goals)
        val contributionRepository = FakeGoalContributionRepository(contributions)
        val calculateGoalProgress = CalculateGoalProgressUseCase(
            goalRepository,
            contributionRepository,
            FakeAccountRepository(),
            FakeLedgerEntryRepository(),
        )
        return GetGoalProjectionUseCase(contributionRepository, calculateGoalProgress)
    }

    @Test
    fun `a known goal returns a projection`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Trip",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
            targetDate = LocalDate(2027, 1, 1),
        )
        val contributions = listOf(
            GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("100"), usd), createdAt = Clock.System.now()),
        )
        val result = useCase(goals = listOf(goal), contributions = contributions).invoke("g1", today)

        assertIs<GetGoalProjectionUseCase.Result.Found>(result)
    }

    @Test
    fun `mixed currency history has no projection`() = runTest {
        val goal = SavingsGoal(id = "g1", name = "Goal", targetAmount = Money(BigDecimal.parseString("520"), usd), currentAmount = Money.zero(usd))
        val history = listOf(GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("386"), CurrencyCode("VES")), createdAt = Clock.System.now()))
        assertIs<GetGoalProjectionUseCase.Result.NotFound>(useCase(goals = listOf(goal), contributions = history)("g1", today))
    }

    @Test
    fun `an unknown goal id is reported not thrown`() = runTest {
        val result = useCase().invoke("missing", today)

        assertIs<GetGoalProjectionUseCase.Result.NotFound>(result)
    }
}
