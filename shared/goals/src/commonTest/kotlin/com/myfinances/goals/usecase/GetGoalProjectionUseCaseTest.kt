package com.myfinances.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.FakeAccountRepository
import com.myfinances.goals.domain.FakeGoalContributionRepository
import com.myfinances.goals.domain.FakeLedgerEntryRepository
import com.myfinances.goals.domain.FakeSavingsGoalRepository
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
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
    fun `an unknown goal id is reported not thrown`() = runTest {
        val result = useCase().invoke("missing", today)

        assertIs<GetGoalProjectionUseCase.Result.NotFound>(result)
    }
}
