package com.myfinances.backup.data.mapper

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class BudgetsMappersTest {

    @Test
    fun `budget round-trips with original id and month preserved`() {
        val original = Budget(
            id = "budget-1",
            categoryId = "cat-1",
            month = LocalDate(2026, 6, 1),
            limit = Money(BigDecimal.parseString("300.00"), CurrencyCode("USD")),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.categoryId, restored.categoryId)
        assertEquals(original.month, restored.month)
        assertEquals(0, original.limit.amount.compareTo(restored.limit.amount))
    }
}
