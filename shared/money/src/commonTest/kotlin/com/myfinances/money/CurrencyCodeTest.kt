package com.myfinances.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CurrencyCodeTest {

    @Test
    fun `CurrencyCode constructor accepts uppercase codes`() {
        val code = CurrencyCode("USD")
        assertEquals("USD", code.value)
    }

    @Test
    fun `CurrencyCode constructor throws for lowercase codes`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyCode("usd")
        }
    }

    @Test
    fun `CurrencyCode constructor throws for mixedcase codes`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyCode("Usd")
        }
    }

    @Test
    fun `CurrencyCode constructor throws for blank codes`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyCode("   ")
        }
    }
}
