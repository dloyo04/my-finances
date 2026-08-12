package com.myfinances.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Parity coverage for [AmountInput], promoted from `feature/onboarding`'s
 * private amount parsers so `:feature:ledger` can reuse the same rules for
 * editing a transaction amount.
 *
 * Every case here mirrors a fixture already proven against the onboarding
 * originals (`AmountParsingTest` in `feature/onboarding`), so a mismatch here
 * would mean the promoted logic diverged from the behavior it was supposed to
 * carry over unchanged.
 */
class AmountInputTest {

    // --- toDecimalOrNull ---

    @Test
    fun `plain digits pass through`() {
        assertEquals("1000", AmountInput.toDecimalOrNull("1000"))
    }

    @Test
    fun `a dot decimal is kept`() {
        assertEquals("1000.50", AmountInput.toDecimalOrNull("1000.50"))
    }

    @Test
    fun `a comma decimal becomes a dot`() {
        assertEquals("1000.50", AmountInput.toDecimalOrNull("1000,50"))
    }

    @Test
    fun `dot grouping with comma decimal resolves to the plain number`() {
        assertEquals("1234.56", AmountInput.toDecimalOrNull("1.234,56"))
    }

    @Test
    fun `comma grouping with dot decimal resolves to the plain number`() {
        assertEquals("1234.56", AmountInput.toDecimalOrNull("1,234.56"))
    }

    @Test
    fun `several grouping separators are all removed`() {
        assertEquals("1234567.89", AmountInput.toDecimalOrNull("1.234.567,89"))
        assertEquals("1234567.89", AmountInput.toDecimalOrNull("1,234,567.89"))
    }

    @Test
    fun `surrounding whitespace is ignored`() {
        assertEquals("42.00", AmountInput.toDecimalOrNull("  42,00  "))
    }

    @Test
    fun `a negative amount parses and is rejected later by the domain`() {
        assertEquals("-5", AmountInput.toDecimalOrNull("-5"))
    }

    @Test
    fun `nothing typed yet is not an error`() {
        assertNull(AmountInput.toDecimalOrNull(""))
        assertNull(AmountInput.toDecimalOrNull("   "))
    }

    @Test
    fun `text that is not a number is refused`() {
        assertNull(AmountInput.toDecimalOrNull("mil pesos"))
        assertNull(AmountInput.toDecimalOrNull("12abc"))
        assertNull(AmountInput.toDecimalOrNull("1e9"))
    }

    @Test
    fun `a malformed mix of separators is refused rather than guessed at`() {
        assertNull(AmountInput.toDecimalOrNull("1.2.3.4"))
        assertNull(AmountInput.toDecimalOrNull("1,2,3,4"))
        assertNull(AmountInput.toDecimalOrNull("1,2.3,4"))
        assertNull(AmountInput.toDecimalOrNull("-"))
        assertNull(AmountInput.toDecimalOrNull("1..2"))
    }

    @Test
    fun `a separator with nothing after it is refused`() {
        assertNull(AmountInput.toDecimalOrNull("100,"))
        assertNull(AmountInput.toDecimalOrNull("100."))
    }

    @Test
    fun `a lone separator with three digits behind it is refused rather than guessed`() {
        assertNull(AmountInput.toDecimalOrNull("1.500"))
        assertNull(AmountInput.toDecimalOrNull("1,500"))
        assertNull(AmountInput.toDecimalOrNull("25.000"))
    }

    @Test
    fun `fewer than three digits after a lone separator is unambiguous and parses`() {
        assertEquals("1.5", AmountInput.toDecimalOrNull("1,5"))
        assertEquals("1.50", AmountInput.toDecimalOrNull("1,50"))
        assertEquals("1.5", AmountInput.toDecimalOrNull("1.5"))
    }

    @Test
    fun `more than three digits after a lone separator is not grouping either`() {
        assertEquals("1.5000", AmountInput.toDecimalOrNull("1,5000"))
    }

    @Test
    fun `the ambiguity disappears once both separators are present`() {
        assertEquals("1500.75", AmountInput.toDecimalOrNull("1.500,75"))
        assertEquals("1500.75", AmountInput.toDecimalOrNull("1,500.75"))
    }

    // --- isNegative ---

    @Test
    fun `a leading minus with a nonzero digit is negative`() {
        assertTrue(AmountInput.isNegative("-5"))
        assertTrue(AmountInput.isNegative("-1.500"))
    }

    @Test
    fun `a leading minus on zero is not negative`() {
        assertFalse(AmountInput.isNegative("-0"))
        assertFalse(AmountInput.isNegative("-0,00"))
    }

    @Test
    fun `no leading minus is not negative`() {
        assertFalse(AmountInput.isNegative("5"))
        assertFalse(AmountInput.isNegative(""))
    }

    // --- isAmbiguousGrouping ---

    @Test
    fun `a lone separator with exactly three digits is ambiguous`() {
        assertTrue(AmountInput.isAmbiguousGrouping("1.500"))
        assertTrue(AmountInput.isAmbiguousGrouping("1,500"))
        assertTrue(AmountInput.isAmbiguousGrouping("25.000"))
        assertTrue(AmountInput.isAmbiguousGrouping("-1.500"))
    }

    @Test
    fun `fewer or more than three digits after a lone separator is not ambiguous`() {
        assertFalse(AmountInput.isAmbiguousGrouping("1.5"))
        assertFalse(AmountInput.isAmbiguousGrouping("1.5000"))
    }
}
