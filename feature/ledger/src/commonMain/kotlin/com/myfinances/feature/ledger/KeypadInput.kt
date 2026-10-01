package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ui.keypad.KeypadKey

/**
 * Turns keypad taps into amount text, as pure functions over the text typed so far.
 *
 * The amount lives as text rather than a number so a half-typed value ("12.", "0.0") survives
 * between keys. Every rule here refuses a key by returning the text unchanged, so the caller
 * never has to tell "accepted" from "ignored".
 *
 * The text is always canonical: ASCII digits and at most one `.`. That is why [toDecimalOrNull]
 * does not go through `AmountInput.toDecimalOrNull`: that parser exists to resolve what a person
 * typed in either locale convention, and it refuses a lone separator followed by exactly three
 * digits as ambiguous. On a keypad nothing is ambiguous, and a three-decimal currency
 * legitimately produces "1.255".
 */
internal object KeypadInput {

    /**
     * Longest whole-number part the keypad accepts. Twelve digits keeps every value comfortably
     * inside what `Money` holds at its internal precision, and no personal ledger needs more.
     */
    const val MAX_INTEGER_DIGITS = 12

    /**
     * The text after pressing [key]. [maxFractionDigits] is the active currency's decimal places;
     * zero means the point itself is refused.
     */
    fun apply(text: String, key: KeypadKey, maxFractionDigits: Int): String = when (key) {
        is KeypadKey.Digit -> appendDigit(text, key.value, maxFractionDigits)
        KeypadKey.Decimal -> appendPoint(text, maxFractionDigits)
        KeypadKey.Backspace -> text.dropLast(1)
    }

    private fun appendDigit(text: String, digit: Int, maxFractionDigits: Int): String {
        val point = text.indexOf('.')
        return when {
            // A lone zero is a placeholder, not a digit the user means to keep: "0" then "7" is 7.
            text == "0" -> digit.toString()
            point >= 0 -> if (text.length - point - 1 >= maxFractionDigits) text else text + digit
            text.length >= MAX_INTEGER_DIGITS -> text
            else -> text + digit
        }
    }

    private fun appendPoint(text: String, maxFractionDigits: Int): String = when {
        maxFractionDigits == 0 -> text
        '.' in text -> text
        text.isEmpty() -> "0."
        else -> "$text."
    }

    /**
     * The decimal value of keypad [text], or `null` for empty text. A trailing point is a key the
     * user just pressed, not part of the value, so "12." reads as 12.
     */
    fun toDecimalOrNull(text: String): BigDecimal? {
        val canonical = text.removeSuffix(".")
        return if (canonicalAmount.matches(canonical)) BigDecimal.parseString(canonical) else null
    }

    /** [text] with a comma between each group of three whole-number digits, for display only. */
    fun grouped(text: String): String {
        val whole = text.substringBefore('.')
        val rest = text.substring(whole.length)
        val head = whole.length % GROUP_SIZE
        val groups = buildList {
            if (head != 0) add(whole.substring(0, head))
            for (start in head until whole.length step GROUP_SIZE) add(whole.substring(start, start + GROUP_SIZE))
        }
        return groups.joinToString(",") + rest
    }

    private const val GROUP_SIZE = 3

    // Compiled once: the amount is re-parsed on every keystroke.
    private val canonicalAmount = Regex("""^\d+(\.\d+)?$""")
}
