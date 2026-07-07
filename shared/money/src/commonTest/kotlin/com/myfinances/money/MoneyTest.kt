package com.myfinances.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")

    // --- Construction ---

    @Test
    fun `zero money has zero amount`() {
        val money = Money.zero(usd)
        assertEquals(BigDecimal.ZERO, money.amount)
        assertEquals(usd, money.currency)
    }

    @Test
    fun `money stores exact decimal without loss`() {
        val precise = BigDecimal.parseString("1.12345678")
        val money = Money(precise, usd)
        assertEquals(precise, money.amount)
    }

    @Test
    fun `money allows negative amounts`() {
        val money = Money(BigDecimal.parseString("-100.50"), usd)
        assertTrue(money.amount < BigDecimal.ZERO)
    }

    // --- Addition ---

    @Test
    fun `add two same-currency money values`() {
        val a = Money(BigDecimal.parseString("100.00"), usd)
        val b = Money(BigDecimal.parseString("50.25"), usd)
        val result = a + b
        assertEquals(BigDecimal.parseString("150.25"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `add with zero returns same amount`() {
        val a = Money(BigDecimal.parseString("42.00"), usd)
        val result = a + Money.zero(usd)
        assertEquals(a.amount, result.amount)
    }

    @Test
    fun `add different currencies throws`() {
        val a = Money(BigDecimal.parseString("100.00"), usd)
        val b = Money(BigDecimal.parseString("50.00"), eur)
        assertFailsWith<CurrencyMismatchException> { a + b }
    }

    // --- Subtraction ---

    @Test
    fun `subtract same-currency money values`() {
        val a = Money(BigDecimal.parseString("200.00"), usd)
        val b = Money(BigDecimal.parseString("75.50"), usd)
        val result = a - b
        assertEquals(BigDecimal.parseString("124.50"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `subtract resulting in negative`() {
        val a = Money(BigDecimal.parseString("10.00"), usd)
        val b = Money(BigDecimal.parseString("15.00"), usd)
        val result = a - b
        assertEquals(BigDecimal.parseString("-5.00"), result.amount)
    }

    @Test
    fun `subtract different currencies throws`() {
        val a = Money(BigDecimal.parseString("100.00"), usd)
        val b = Money(BigDecimal.parseString("50.00"), eur)
        assertFailsWith<CurrencyMismatchException> { a - b }
    }

    // --- Multiply by rate ---

    @Test
    fun `multiply by rate scales amount`() {
        val money = Money(BigDecimal.parseString("100.00"), usd)
        val rate = BigDecimal.parseString("1.25")
        val result = money.multiplyByRate(rate)
        assertEquals(BigDecimal.parseString("125.00"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `multiply by fractional rate keeps 8dp precision`() {
        val money = Money(BigDecimal.parseString("1.00"), usd)
        val rate = BigDecimal.parseString("1.33333333")
        val result = money.multiplyByRate(rate)
        // Result should retain up to 8dp internal precision
        val scale = result.amount.scale
        assertTrue(scale <= 8, "Expected scale <= 8, got $scale")
    }

    // --- Divide by ---

    @Test
    fun `divide by scales amount evenly`() {
        val money = Money(BigDecimal.parseString("100.00"), usd)
        val result = money.divideBy(BigDecimal.parseString("4"))
        assertEquals(BigDecimal.parseString("25.00"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `divide by three way split of a cleanly divisible amount`() {
        val money = Money(BigDecimal.parseString("300.00"), usd)
        val result = money.divideBy(BigDecimal.parseString("3"))
        assertEquals(BigDecimal.parseString("100.00"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `divide by zero throws`() {
        val money = Money(BigDecimal.parseString("100.00"), usd)
        assertFailsWith<IllegalArgumentException> { money.divideBy(BigDecimal.ZERO) }
    }

    // --- Percentage ---

    @Test
    fun `percentage computes a fraction of the amount`() {
        val money = Money(BigDecimal.parseString("200.00"), usd)
        val result = money.percentage(BigDecimal.parseString("20"))
        assertEquals(BigDecimal.parseString("40.00"), result.amount)
        assertEquals(usd, result.currency)
    }

    @Test
    fun `percentage with zero rate returns zero amount`() {
        val money = Money(BigDecimal.parseString("200.00"), usd)
        val result = money.percentage(BigDecimal.ZERO)
        assertEquals(0, BigDecimal.ZERO.compareTo(result.amount))
        assertEquals(usd, result.currency)
    }

    // --- Rounding ---

    @Test
    fun `roundToDisplay uses half-even at 2dp`() {
        // 2.345 -> half-even rounds to 2.34 (4 is even)
        val money = Money(BigDecimal.parseString("2.345"), usd)
        val rounded = money.roundToDisplay()
        assertEquals(BigDecimal.parseString("2.34"), rounded.amount)
    }

    @Test
    fun `roundToDisplay half-even rounds up when odd`() {
        // 2.355 -> half-even rounds to 2.36 (6 is even)
        val money = Money(BigDecimal.parseString("2.355"), usd)
        val rounded = money.roundToDisplay()
        assertEquals(BigDecimal.parseString("2.36"), rounded.amount)
    }

    @Test
    fun `internal 8dp precision is retained before rounding`() {
        val money = Money(BigDecimal.parseString("1.12345678"), usd)
        // Raw amount must keep full precision
        assertEquals(BigDecimal.parseString("1.12345678"), money.amount)
        // Only roundToDisplay should truncate
        val rounded = money.roundToDisplay()
        assertEquals(BigDecimal.parseString("1.12"), rounded.amount)
    }

    // --- Comparison ---

    @Test
    fun `compare equal amounts`() {
        val a = Money(BigDecimal.parseString("100.00"), usd)
        val b = Money(BigDecimal.parseString("100.00"), usd)
        assertEquals(0, a.compareTo(b))
    }

    @Test
    fun `compare less than`() {
        val a = Money(BigDecimal.parseString("50.00"), usd)
        val b = Money(BigDecimal.parseString("100.00"), usd)
        assertTrue(a < b)
    }

    @Test
    fun `compare greater than`() {
        val a = Money(BigDecimal.parseString("200.00"), usd)
        val b = Money(BigDecimal.parseString("100.00"), usd)
        assertTrue(a > b)
    }

    // --- toString / formatting ---

    @Test
    fun `toString formats with 2dp and currency code`() {
        val money = Money(BigDecimal.parseString("1234.5"), usd)
        val str = money.toDisplayString()
        assertEquals("USD 1234.50", str)
    }

    @Test
    fun `toString negative amount formats correctly`() {
        val money = Money(BigDecimal.parseString("-99.9"), usd)
        val str = money.toDisplayString()
        assertEquals("USD -99.90", str)
    }

    @Test
    fun `toString formats JPY with 0dp`() {
        val money = Money(BigDecimal.parseString("1234.5"), CurrencyCode("JPY"))
        val str = money.toDisplayString()
        // 1234.5 rounds half-even to 1234
        assertEquals("JPY 1234", str)
    }

    @Test
    fun `toString formats KWD with 3dp`() {
        val money = Money(BigDecimal.parseString("1234.5"), CurrencyCode("KWD"))
        val str = money.toDisplayString()
        assertEquals("KWD 1234.500", str)
    }
}
