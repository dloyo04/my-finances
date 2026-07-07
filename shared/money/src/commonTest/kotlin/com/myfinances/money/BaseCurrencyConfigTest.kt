package com.myfinances.money

import kotlin.test.Test
import kotlin.test.assertEquals

class BaseCurrencyConfigTest {

    @Test
    fun `defaults to USD when no initial currency is provided`() {
        val config = BaseCurrencyConfig()

        assertEquals(CurrencyCode("USD"), config.baseCurrency)
        assertEquals(CurrencyCode("USD"), config.baseCurrencyFlow.value)
    }

    @Test
    fun `honors an explicit initial currency`() {
        val config = BaseCurrencyConfig(initialCurrency = CurrencyCode("EUR"))

        assertEquals(CurrencyCode("EUR"), config.baseCurrency)
        assertEquals(CurrencyCode("EUR"), config.baseCurrencyFlow.value)
    }

    @Test
    fun `setting baseCurrency updates the property and the flow together`() {
        val config = BaseCurrencyConfig()

        config.baseCurrency = CurrencyCode("VES")

        assertEquals(CurrencyCode("VES"), config.baseCurrency)
        assertEquals(CurrencyCode("VES"), config.baseCurrencyFlow.value)
    }
}
