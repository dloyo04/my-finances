package com.nomoney.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CategoryAllocationTest {

    private val usd = CurrencyCode("USD")

    @Test
    fun `allocation with positive amount is accepted`() {
        val allocation = CategoryAllocation(
            categoryId = "cat-groceries",
            amount = Money(BigDecimal.fromInt(60), usd),
        )
        assertEquals("cat-groceries", allocation.categoryId)
    }

    @Test
    fun `allocation with zero amount is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            CategoryAllocation(
                categoryId = "cat-groceries",
                amount = Money(BigDecimal.ZERO, usd),
            )
        }
    }

    @Test
    fun `allocation with negative amount is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            CategoryAllocation(
                categoryId = "cat-groceries",
                amount = Money(BigDecimal.fromInt(-10), usd),
            )
        }
    }
}
