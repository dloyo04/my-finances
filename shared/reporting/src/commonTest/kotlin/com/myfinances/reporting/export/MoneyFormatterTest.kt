package com.myfinances.reporting.export

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyFormatterTest {

    @Test
    fun `format uses the currency's symbol and decimal places`() {
        val money = Money(BigDecimal.parseString("1234.5"), CurrencyCode("USD"))

        assertEquals("$ 1234.50", MoneyFormatter.format(money))
    }

    @Test
    fun `format rounds to the currency's own decimal places using half-even`() {
        val money = Money(BigDecimal.parseString("10.005"), CurrencyCode("USD"))

        assertEquals("$ 10.00", MoneyFormatter.format(money))
    }

    @Test
    fun `formatPlain omits the currency symbol`() {
        val money = Money(BigDecimal.parseString("99"), CurrencyCode("EUR"))

        assertEquals("99.00", MoneyFormatter.formatPlain(money))
    }

    @Test
    fun `format pads whole numbers with trailing zero decimals`() {
        val money = Money(BigDecimal.parseString("5"), CurrencyCode("VES"))

        assertEquals("Bs. 5.00", MoneyFormatter.format(money))
    }
}
