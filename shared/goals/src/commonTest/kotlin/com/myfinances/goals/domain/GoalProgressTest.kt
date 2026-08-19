package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.CurrencyMismatchException
import com.myfinances.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GoalProgressTest {

    private val usd = CurrencyCode("USD")

    private fun goal(target: String) = SavingsGoal(
        id = "g1",
        name = "Emergency fund",
        targetAmount = Money(BigDecimal.parseString(target), usd),
        currentAmount = Money.zero(usd),
    )

    @Test
    fun `remaining is target minus current`() {
        val progress = GoalProgress(goal("1000"), Money(BigDecimal.parseString("300"), usd))

        assertEquals(Money(BigDecimal.parseString("700"), usd), progress.remaining)
    }

    @Test
    fun `percentComplete computes current over target as a percentage`() {
        val progress = GoalProgress(goal("1000"), Money(BigDecimal.parseString("250"), usd))

        assertEquals(BigDecimal.parseString("25.0000"), progress.percentComplete)
    }

    @Test
    fun `isComplete is false while below target`() {
        val progress = GoalProgress(goal("1000"), Money(BigDecimal.parseString("500"), usd))

        assertFalse(progress.isComplete)
    }

    @Test
    fun `isComplete is true once current reaches the target`() {
        val progress = GoalProgress(goal("1000"), Money(BigDecimal.parseString("1000"), usd))

        assertTrue(progress.isComplete)
    }

    @Test
    fun `a GoalProgress built with mismatched currencies throws instead of lying`() {
        val eur = CurrencyCode("EUR")

        assertFailsWith<CurrencyMismatchException> {
            GoalProgress(goal("1000"), Money(BigDecimal.parseString("500"), eur))
        }
    }
}
