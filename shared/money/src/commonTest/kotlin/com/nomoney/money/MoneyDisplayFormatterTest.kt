package com.nomoney.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class MoneyDisplayFormatterTest {

    private val usd = CurrencyCode("USD")
    private val jpy = CurrencyCode("JPY")
    private val kwd = CurrencyCode("KWD")
    private val ves = CurrencyCode("VES")
    private val usdt = CurrencyCode("USDT")
    private val eur = CurrencyCode("EUR")
    private val gbp = CurrencyCode("GBP")
    private val brl = CurrencyCode("BRL")

    @Test
    fun `compact money keeps the minus sign and masks both sign and value in private mode`() {
        val debt = Money(BigDecimal.parseString("-10"), usd)
        assertEquals("−$ 10.00", MoneyDisplayFormatter.compact(debt))
        assertEquals("$ •••", MoneyDisplayFormatter.compact(debt, privacyHidden = true))
    }

    @Test
    fun `positive amount input accepts decimal commas and rejects invalid or nonpositive amounts`() {
        assertEquals(BigDecimal.parseString("12.75"), parsePositiveAmount(" 12,75 "))
        for (input in listOf("", "abc", "0", "-1")) assertEquals(null, parsePositiveAmount(input))
    }

    // --- Sign derivation ---

    @Test
    fun `positive amount yields POSITIVE sign with plus glyph`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("10.00"), usd))
        assertEquals(MoneySign.POSITIVE, result.sign)
        assertEquals("+", result.sign.glyph)
    }

    @Test
    fun `negative amount yields NEGATIVE sign encoded as codepoint 0x2212`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("-10.00"), usd))
        assertEquals(MoneySign.NEGATIVE, result.sign)
        assertEquals(0x2212, result.sign.glyph.single().code)
        assertNotEquals(0x002D, result.sign.glyph.single().code)
    }

    @Test
    fun `zero amount yields NONE sign with empty glyph`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.ZERO, usd))
        assertEquals(MoneySign.NONE, result.sign)
        assertEquals("", result.sign.glyph)
    }

    @Test
    fun `negative zero amount yields NONE sign`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("-0.00"), usd))
        assertEquals(MoneySign.NONE, result.sign)
    }

    // --- Thousands grouping boundaries ---

    @Test
    fun `amount below one thousand has no separator`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("999"), usd))
        assertEquals("999.00", result.amount)
    }

    @Test
    fun `amount at exactly one thousand has one separator`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1000"), usd))
        assertEquals("1,000.00", result.amount)
    }

    @Test
    fun `five digit amount has one separator`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("12480"), usd))
        assertEquals("12,480.00", result.amount)
    }

    @Test
    fun `six digit amount has one separator`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("999999"), usd))
        assertEquals("999,999.00", result.amount)
    }

    @Test
    fun `seven digit amount has two separators`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1234567"), usd))
        assertEquals("1,234,567.00", result.amount)
    }

    @Test
    fun `fraction digits are never grouped`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("4812.65"), usd))
        assertEquals("4,812.65", result.amount)
    }

    // --- Per-currency decimal precision ---

    @Test
    fun `JPY renders zero fraction digits and no dot`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("12480"), jpy))
        assertEquals("¥", result.symbol)
        assertEquals("12,480", result.amount)
    }

    @Test
    fun `KWD renders three fraction digits`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("45.5"), kwd))
        assertEquals("KD", result.symbol)
        assertEquals("45.500", result.amount)
    }

    @Test
    fun `USD renders exactly two fraction digits`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("4812.65"), usd))
        assertEquals("4,812.65", result.amount)
    }

    @Test
    fun `VES renders exactly two fraction digits`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("4812.65"), ves))
        assertEquals("4,812.65", result.amount)
    }

    // --- HALF_EVEN rounding tie ---

    @Test
    fun `HALF_EVEN tie rounds to the nearest even digit not always up`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("2.005"), usd))
        assertEquals("2.00", result.amount)
    }

    // --- Currency symbol mapping (all 8 catalog currencies in scope) ---

    @Test
    fun `USD maps to dollar symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), usd))
        assertEquals("$", result.symbol)
    }

    @Test
    fun `VES maps to bolivar symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), ves))
        assertEquals("Bs.", result.symbol)
    }

    @Test
    fun `USDT maps to tether symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), usdt))
        assertEquals("₮", result.symbol)
    }

    @Test
    fun `EUR maps to euro symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), eur))
        assertEquals("€", result.symbol)
    }

    @Test
    fun `GBP maps to pound symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), gbp))
        assertEquals("£", result.symbol)
    }

    @Test
    fun `BRL maps to real symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), brl))
        assertEquals("R$", result.symbol)
    }

    @Test
    fun `JPY maps to yen symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), jpy))
        assertEquals("¥", result.symbol)
    }

    @Test
    fun `KWD maps to dinar symbol`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("1"), kwd))
        assertEquals("KD", result.symbol)
    }

    @Test
    fun `symbol and amount remain separate fields on FormattedMoney`() {
        val result = MoneyDisplayFormatter.format(Money(BigDecimal.parseString("10.00"), usd))
        assertEquals("$", result.symbol)
        assertEquals("10.00", result.amount)
    }

    // --- Unknown currency ---

    @Test
    fun `unknown currency code throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            MoneyDisplayFormatter.format(Money(BigDecimal.parseString("10"), CurrencyCode("XYZ")))
        }
    }

    // --- Purity ---

    @Test
    fun `formatting the same money value twice yields equal results`() {
        val money = Money(BigDecimal.parseString("1234.56"), usd)
        val first = MoneyDisplayFormatter.format(money)
        val second = MoneyDisplayFormatter.format(money)
        assertEquals(first, second)
    }
}
