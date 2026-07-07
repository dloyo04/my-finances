package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoalAnalyticsServiceTest {

    private val usd = CurrencyCode("USD")

    private fun goal(target: String) = SavingsGoal(
        id = "g1",
        name = "Emergency fund",
        targetAmount = Money(BigDecimal.parseString(target), usd),
        currentAmount = Money.zero(usd),
    )

    private fun contribution(id: String, delta: String, createdAt: String) = GoalContribution(
        id = id,
        goalId = "g1",
        delta = Money(BigDecimal.parseString(delta), usd),
        createdAt = Instant.parse(createdAt),
    )

    @Test
    fun `returns zero average and null completion date with no contribution history`() {
        val service = GoalAnalyticsService()

        val projection = service.project(goal("1000"), Money.zero(usd), emptyList(), LocalDate(2026, 1, 1))

        assertEquals(Money.zero(usd), projection.averageMonthlyContribution)
        assertNull(projection.estimatedCompletionDate)
    }

    @Test
    fun `averages total contributed over distinct months observed`() {
        val service = GoalAnalyticsService()
        val contributions = listOf(
            contribution("c1", "100", "2026-01-05T00:00:00Z"),
            contribution("c2", "100", "2026-02-05T00:00:00Z"),
        )

        val projection = service.project(goal("1000"), Money.zero(usd), contributions, LocalDate(2026, 3, 1))

        assertEquals(Money(BigDecimal.parseString("100"), usd), projection.averageMonthlyContribution)
    }

    @Test
    fun `estimates a completion date from the average monthly rate`() {
        val service = GoalAnalyticsService()
        val contributions = listOf(
            contribution("c1", "100", "2026-01-05T00:00:00Z"),
        )

        // remaining = 1000 - 0 = 1000; average = 100/month -> 10 months from asOf
        val projection = service.project(goal("1000"), Money.zero(usd), contributions, LocalDate(2026, 1, 1))

        assertEquals(LocalDate(2026, 11, 1), projection.estimatedCompletionDate)
    }

    @Test
    fun `returns asOf as completion date when already at or past target`() {
        val service = GoalAnalyticsService()
        val contributions = listOf(contribution("c1", "100", "2026-01-05T00:00:00Z"))

        val projection = service.project(
            goal("1000"),
            currentAmount = Money(BigDecimal.parseString("1000"), usd),
            contributions = contributions,
            asOf = LocalDate(2026, 3, 1),
        )

        assertEquals(LocalDate(2026, 3, 1), projection.estimatedCompletionDate)
    }

    @Test
    fun `returns null completion date when average contribution is not positive`() {
        val service = GoalAnalyticsService()
        val contributions = listOf(contribution("c1", "-50", "2026-01-05T00:00:00Z"))

        val projection = service.project(goal("1000"), Money.zero(usd), contributions, LocalDate(2026, 1, 1))

        assertNull(projection.estimatedCompletionDate)
    }
}
