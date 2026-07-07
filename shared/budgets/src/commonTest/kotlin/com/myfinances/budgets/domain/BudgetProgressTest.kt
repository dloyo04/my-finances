package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BudgetProgressTest {

    private val usd = CurrencyCode("USD")

    private fun budget(limit: String) = Budget(
        id = "b1",
        categoryId = "food",
        month = LocalDate(2026, 1, 1),
        limit = Money(BigDecimal.parseString(limit), usd),
    )

    @Test
    fun `remaining is limit minus spent`() {
        val progress = BudgetProgress(budget("500"), Money(BigDecimal.parseString("200"), usd))

        assertEquals(Money(BigDecimal.parseString("300"), usd), progress.remaining)
    }

    @Test
    fun `remaining is negative when over budget`() {
        val progress = BudgetProgress(budget("500"), Money(BigDecimal.parseString("600"), usd))

        assertEquals(Money(BigDecimal.parseString("-100"), usd), progress.remaining)
        assertTrue(progress.isOverBudget)
    }

    @Test
    fun `percentUsed computes spent over limit as a percentage`() {
        val progress = BudgetProgress(budget("200"), Money(BigDecimal.parseString("50"), usd))

        assertEquals(BigDecimal.parseString("25.0000"), progress.percentUsed)
    }

    @Test
    fun `isOverBudget is false when spent is under the limit`() {
        val progress = BudgetProgress(budget("500"), Money(BigDecimal.parseString("100"), usd))

        assertFalse(progress.isOverBudget)
    }

    @Test
    fun `isOverBudget is true when spent exactly equals the limit`() {
        val progress = BudgetProgress(budget("500"), Money(BigDecimal.parseString("500"), usd))

        assertTrue(progress.isOverBudget)
    }
}
