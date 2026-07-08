package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFailsWith

class BudgetTest {

    private val usd = CurrencyCode("USD")
    private val month = LocalDate(2026, 1, 1)

    @Test
    fun `zero assigned amount is now accepted`() {
        // A zero monthly assignment is a legitimate YNAB state (R-BUD-11 / OQ-1).
        Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.ZERO, usd))
    }

    @Test
    fun `negative assigned amount is still rejected`() {
        assertFailsWith<IllegalArgumentException> {
            Budget(id = "b1", categoryId = "food", month = month, limit = Money(BigDecimal.parseString("-1"), usd))
        }
    }
}
