package com.myfinances.backup.data.mapper

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.ContributionSource
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class GoalsMappersTest {

    @Test
    fun `archived savings goal round-trips with archivedAt intact`() {
        val original = SavingsGoal(
            id = "goal-1",
            name = "Emergency fund",
            targetAmount = Money(BigDecimal.parseString("5000.00"), CurrencyCode("USD")),
            currentAmount = Money(BigDecimal.parseString("1200.00"), CurrencyCode("USD")),
            targetDate = LocalDate(2027, 1, 1),
            archivedAt = LocalDate(2026, 3, 1),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.archivedAt, restored.archivedAt)
        assertNotNull(restored.archivedAt)
    }

    @Test
    fun `goal contribution round-trips with related transaction link preserved`() {
        val original = GoalContribution(
            id = "contrib-1",
            goalId = "goal-1",
            delta = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
            note = "Bonus deposit",
            source = ContributionSource.MANUAL,
            relatedTransactionId = "entry-1",
            createdAt = Instant.parse("2026-03-01T00:00:00Z"),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.relatedTransactionId, restored.relatedTransactionId)
        assertEquals(0, original.delta.amount.compareTo(restored.delta.amount))
    }
}
