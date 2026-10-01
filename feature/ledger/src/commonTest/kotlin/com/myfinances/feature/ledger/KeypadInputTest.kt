package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ui.keypad.KeypadKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KeypadInputTest {

    private val point = KeypadKey.Decimal
    private val back = KeypadKey.Backspace

    private fun digit(value: Int) = KeypadKey.Digit(value)

    private fun type(maxFractionDigits: Int, vararg keys: KeypadKey): String =
        keys.fold("") { text, key -> KeypadInput.apply(text, key, maxFractionDigits) }

    @Test
    fun `digits append to the text`() {
        assertEquals("125", type(2, digit(1), digit(2), digit(5)))
    }

    @Test
    fun `a second decimal point is ignored`() {
        assertEquals("12.5", KeypadInput.apply("12.5", point, maxFractionDigits = 2))
        assertEquals("12.", KeypadInput.apply("12.", point, maxFractionDigits = 2))
    }

    @Test
    fun `a decimal point after digits is accepted`() {
        assertEquals("12.", KeypadInput.apply("12", point, maxFractionDigits = 2))
    }

    @Test
    fun `a leading decimal point becomes zero point`() {
        assertEquals("0.", KeypadInput.apply("", point, maxFractionDigits = 2))
    }

    @Test
    fun `a leading zero followed by a digit drops the zero`() {
        assertEquals("7", type(2, digit(0), digit(7)))
    }

    @Test
    fun `a leading zero followed by another zero stays a single zero`() {
        assertEquals("0", type(2, digit(0), digit(0)))
    }

    @Test
    fun `a zero after the point is kept`() {
        assertEquals("0.05", type(2, digit(0), point, digit(0), digit(5)))
    }

    @Test
    fun `a two decimal currency refuses a third fraction digit`() {
        assertEquals("3.25", KeypadInput.apply("3.25", digit(9), maxFractionDigits = 2))
    }

    @Test
    fun `a zero decimal currency refuses the point`() {
        assertEquals("500", KeypadInput.apply("500", point, maxFractionDigits = 0))
        assertEquals("", KeypadInput.apply("", point, maxFractionDigits = 0))
    }

    @Test
    fun `a three decimal currency accepts a third fraction digit`() {
        assertEquals("1.255", KeypadInput.apply("1.25", digit(5), maxFractionDigits = 3))
    }

    @Test
    fun `a three decimal currency refuses a fourth fraction digit`() {
        assertEquals("1.255", KeypadInput.apply("1.255", digit(1), maxFractionDigits = 3))
    }

    @Test
    fun `backspace removes the last character`() {
        assertEquals("12.", KeypadInput.apply("12.5", back, maxFractionDigits = 2))
        assertEquals("1", KeypadInput.apply("12", back, maxFractionDigits = 2))
    }

    @Test
    fun `backspace on empty text is a no-op`() {
        assertEquals("", KeypadInput.apply("", back, maxFractionDigits = 2))
    }

    @Test
    fun `the integer part is capped at twelve digits`() {
        val full = "123456789012"

        assertEquals(full, KeypadInput.apply(full, digit(3), maxFractionDigits = 2))
        assertEquals("12345678901", KeypadInput.apply("1234567890", digit(1), maxFractionDigits = 2))
    }

    @Test
    fun `fraction digits are still accepted after a full integer part`() {
        assertEquals("123456789012.5", type(2, *"123456789012".map { digit(it.digitToInt()) }.toTypedArray(), point, digit(5)))
    }

    @Test
    fun `every reachable text parses to a decimal once a trailing point is ignored`() {
        val keys = listOf(
            digit(0), digit(1), digit(5), digit(9), point, back, point, digit(0), digit(3), digit(7),
        )
        // Every key pressed from every prefix, for each precision, so the invariant is checked
        // against states the keypad can really reach rather than a hand-picked few.
        for (maxFractionDigits in 0..3) {
            var frontier = setOf("")
            repeat(5) {
                frontier = frontier.flatMap { text -> keys.map { KeypadInput.apply(text, it, maxFractionDigits) } }.toSet()
                for (text in frontier) {
                    if (text.isEmpty()) continue
                    assertNotNull(KeypadInput.toDecimalOrNull(text), "text '$text' at $maxFractionDigits digits")
                }
            }
        }
    }

    private fun decimal(text: String): BigDecimal = assertNotNull(KeypadInput.toDecimalOrNull(text), "text '$text'")

    @Test
    fun `a trailing point parses as the whole number`() {
        assertEquals(0, BigDecimal.parseString("12").compareTo(decimal("12.")))
    }

    @Test
    fun `a bare zero point parses as zero`() {
        assertEquals(0, BigDecimal.ZERO.compareTo(decimal("0.")))
    }

    @Test
    fun `a three digit fraction is read as a fraction and not as grouping`() {
        assertEquals(0, BigDecimal.parseString("1.255").compareTo(decimal("1.255")))
    }

    @Test
    fun `empty text has no decimal value`() {
        assertNull(KeypadInput.toDecimalOrNull(""))
    }

    @Test
    fun `grouping inserts a comma every three integer digits`() {
        assertEquals("1,234,567.5", KeypadInput.grouped("1234567.5"))
        assertEquals("999", KeypadInput.grouped("999"))
        assertEquals("1,000", KeypadInput.grouped("1000"))
    }

    @Test
    fun `grouping keeps a trailing point so the pressed key stays visible`() {
        assertEquals("1,234.", KeypadInput.grouped("1234."))
        assertEquals("0.", KeypadInput.grouped("0."))
    }

    @Test
    fun `grouping empty text stays empty`() {
        assertEquals("", KeypadInput.grouped(""))
    }

    @Test
    fun `grouping only inserts separators and never changes a digit`() {
        val text = type(2, digit(1), digit(2), digit(3), digit(4), point, digit(5))

        assertEquals("1,234.5", KeypadInput.grouped(text))
        assertEquals(text, KeypadInput.grouped(text).replace(",", ""))
    }
}
