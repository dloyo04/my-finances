package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class CrossRateTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val eur = CurrencyCode("EUR")

    private fun decimal(value: String) = BigDecimal.parseString(value)

    private fun money(value: String, currency: CurrencyCode) = Money(decimal(value), currency)

    private fun assertSameAmount(expected: String, actual: Money) {
        assertEquals(
            0,
            decimal(expected).compareTo(actual.amount),
            "expected $expected but got ${actual.amount.toStringExpanded()}",
        )
    }

    // --- orientation ---

    @Test
    fun `a quote of at least one keeps its base as the strong currency`() {
        val rate = CrossRate.oriented(usd, ves, decimal("38.50"))

        assertEquals(usd, rate.strong)
        assertEquals(ves, rate.weak)
        assertEquals(0, decimal("38.50").compareTo(rate.weakPerStrong))
    }

    @Test
    fun `a quote below one is flipped so the strong currency comes first`() {
        val rate = CrossRate.oriented(ves, usd, decimal("0.025"))

        assertEquals(usd, rate.strong)
        assertEquals(ves, rate.weak)
        assertEquals(0, decimal("40").compareTo(rate.weakPerStrong))
    }

    @Test
    fun `a quote of exactly one keeps its base as the strong currency`() {
        val rate = CrossRate.oriented(eur, usd, decimal("1.00"))

        assertEquals(eur, rate.strong)
        assertEquals(usd, rate.weak)
    }

    @Test
    fun `a quote just below one flips while one just above does not`() {
        val justBelowOne = CrossRate.oriented(eur, usd, decimal("0.99"))
        val justAboveOne = CrossRate.oriented(eur, usd, decimal("1.01"))

        assertEquals(usd, justBelowOne.strong)
        assertEquals(eur, justAboveOne.strong)
    }

    @Test
    fun `a quote that is not positive cannot be oriented`() {
        assertFailsWith<IllegalArgumentException> { CrossRate.oriented(usd, ves, decimal("0")) }
        assertFailsWith<IllegalArgumentException> { CrossRate.oriented(usd, ves, decimal("-2")) }
    }

    // --- convert ---

    @Test
    fun `converting from the strong currency multiplies`() {
        val rate = CrossRate.oriented(usd, ves, decimal("38.50"))

        val received = rate.convert(money("100", usd))

        assertEquals(ves, received.currency)
        assertSameAmount("3850.00", received)
    }

    @Test
    fun `converting from the weak currency divides`() {
        val rate = CrossRate.oriented(ves, usd, decimal("0.025"))

        val received = rate.convert(money("400", ves))

        assertEquals(usd, received.currency)
        assertSameAmount("10.00", received)
    }

    @Test
    fun `converting from the weak currency of a directly quoted pair divides`() {
        val rate = CrossRate.oriented(usd, ves, decimal("40.00"))

        val received = rate.convert(money("400", ves))

        assertEquals(usd, received.currency)
        assertSameAmount("10.00", received)
    }

    @Test
    fun `converting a currency that is on neither side is refused`() {
        val rate = CrossRate.oriented(usd, ves, decimal("38.50"))

        assertFailsWith<IllegalArgumentException> { rate.convert(money("5", eur)) }
    }

    // --- value semantics ---

    @Test
    fun `two rates with the same value are equal whatever their scale`() {
        val short = CrossRate(usd, ves, decimal("40"))
        // Money arithmetic pads to eight decimal places, which prints as 40.00000000.
        val padded = CrossRate(usd, ves, money("100", usd).multiplyByRate(decimal("0.4")).amount)

        assertEquals(short, padded)
        assertEquals(short.hashCode(), padded.hashCode())
    }

    @Test
    fun `an inverted quote equals the same rate quoted directly`() {
        val fromInverted = CrossRate.oriented(ves, usd, decimal("0.025"))
        val fromDirect = CrossRate.oriented(usd, ves, decimal("40"))

        assertEquals(fromDirect, fromInverted)
    }

    @Test
    fun `rates with different values or currencies are not equal`() {
        val base = CrossRate(usd, ves, decimal("40"))

        assertNotEquals(base, CrossRate(usd, ves, decimal("41")))
        assertNotEquals(base, CrossRate(usd, eur, decimal("40")))
    }

    // --- invariants ---

    @Test
    fun `a rate must be strictly positive`() {
        assertFailsWith<IllegalArgumentException> { CrossRate(usd, ves, decimal("0")) }
        assertFailsWith<IllegalArgumentException> { CrossRate(usd, ves, decimal("-1")) }
    }

    @Test
    fun `the strong and weak currencies must differ`() {
        assertFailsWith<IllegalArgumentException> { CrossRate(usd, usd, decimal("1")) }
    }
}
