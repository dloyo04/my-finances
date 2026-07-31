package com.myfinances.feature.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The boundary where typed text becomes money.
 *
 * It had no tests at all, which is how it shipped silently mangling one of the
 * two separator conventions it claims to accept. Everything downstream —
 * `Money`, `BigDecimal`, the domain invariants — is exact; this function is the
 * only place where a wrong answer is still a *plausible* answer, so it is the
 * only place that can corrupt an amount without anything noticing.
 */
class AmountParsingTest {

    @Test
    fun `plain digits pass through`() {
        assertEquals("1000", "1000".toDecimalOrNull())
    }

    @Test
    fun `a dot decimal is kept`() {
        assertEquals("1000.50", "1000.50".toDecimalOrNull())
    }

    @Test
    fun `a comma decimal becomes a dot`() {
        assertEquals("1000.50", "1000,50".toDecimalOrNull())
    }

    @Test
    fun `dot grouping with comma decimal resolves to the plain number`() {
        assertEquals("1234.56", "1.234,56".toDecimalOrNull())
    }

    @Test
    fun `comma grouping with dot decimal resolves to the plain number`() {
        // THE BUG. This is standard US formatting and the field accepts it, but
        // the old rule assumed the dot was ALWAYS grouping whenever both
        // separators appeared. It stripped the dot and promoted the comma,
        // turning 1,234.56 into 1.23456 — a value a thousand times too small,
        // accepted by every downstream check, shown back as "Todo listo", and
        // invisible today because the dashboard is still a placeholder.
        assertEquals("1234.56", "1,234.56".toDecimalOrNull())
    }

    @Test
    fun `several grouping separators are all removed`() {
        assertEquals("1234567.89", "1.234.567,89".toDecimalOrNull())
        assertEquals("1234567.89", "1,234,567.89".toDecimalOrNull())
    }

    @Test
    fun `surrounding whitespace is ignored`() {
        assertEquals("42.00", "  42,00  ".toDecimalOrNull())
    }

    @Test
    fun `a negative amount parses and is rejected later by the domain`() {
        // PARSING is not where a negative is refused — `canSubmit` and
        // `toSetupInput` both reject it, so the button never enables and the domain
        // never sees it. This function's job is only to say whether the text is a
        // number, and "-5" is. Keeping the two apart is what lets the refusal carry
        // a field-level message instead of arriving as FailedAt(ACCOUNT), the
        // channel meant for repository errors.
        assertEquals("-5", "-5".toDecimalOrNull())
    }

    @Test
    fun `nothing typed yet is not an error`() {
        assertNull("".toDecimalOrNull())
        assertNull("   ".toDecimalOrNull())
    }

    @Test
    fun `text that is not a number is refused`() {
        assertNull("mil pesos".toDecimalOrNull())
        assertNull("12abc".toDecimalOrNull())
        assertNull("1e9".toDecimalOrNull())
    }

    @Test
    fun `a malformed mix of separators is refused rather than guessed at`() {
        // Better to leave the submit button disabled than to invent a reading of
        // something the user clearly mistyped.
        assertNull("1.2.3.4".toDecimalOrNull())
        assertNull("1,2,3,4".toDecimalOrNull())
        assertNull("1,2.3,4".toDecimalOrNull())
        assertNull("-".toDecimalOrNull())
        assertNull("1..2".toDecimalOrNull())
    }

    @Test
    fun `a separator with nothing after it is refused`() {
        assertNull("100,".toDecimalOrNull())
        assertNull("100.".toDecimalOrNull())
    }

    @Test
    fun `a lone separator with three digits behind it is refused rather than guessed`() {
        // The shape this file exists for. "1.500" is one thousand five hundred to
        // half this app's audience and one and a half to the other half, and the
        // KDoc's own claim — that they write "1.000,50" as readily as "1000.50" — is
        // the evidence that BOTH readings are live. Guessing either way is a
        // thousand-fold error on an opening balance that nothing downstream would
        // catch. Refusing keeps the button disabled until the user types a decimal,
        // which is the only way to learn what they actually meant.
        assertNull("1.500".toDecimalOrNull())
        assertNull("1,500".toDecimalOrNull())
        assertNull("25.000".toDecimalOrNull())
    }

    @Test
    fun `fewer than three digits after a lone separator is unambiguous and parses`() {
        // No convention groups by one or two digits, so there is nothing to resolve
        // — these are decimals in both readings. Refusing them would reject ordinary
        // amounts and is the over-correction this rule has to avoid.
        assertEquals("1.5", "1,5".toDecimalOrNull())
        assertEquals("1.50", "1,50".toDecimalOrNull())
        assertEquals("1.5", "1.5".toDecimalOrNull())
    }

    @Test
    fun `more than three digits after a lone separator is not grouping either`() {
        // Grouping comes in threes. Four digits can only be a decimal.
        assertEquals("1.5000", "1,5000".toDecimalOrNull())
    }

    @Test
    fun `the ambiguity disappears once both separators are present`() {
        // With both, the last one decides, so there is nothing to refuse — this is
        // the case the refusal rule must NOT swallow.
        assertEquals("1500.75", "1.500,75".toDecimalOrNull())
        assertEquals("1500.75", "1,500.75".toDecimalOrNull())
    }
}
