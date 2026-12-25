package com.nomoney.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal

/**
 * The boundary where typed text becomes money.
 *
 * Promoted from `feature/onboarding`'s private amount parsers so any module
 * that needs to turn a user-typed amount into money — onboarding's opening
 * balance today, an edited transaction amount tomorrow — shares one rule
 * instead of growing a second, possibly divergent, copy. A money-parsing rule
 * that disagrees with itself between two screens is a financial-correctness
 * hazard, not a style inconsistency.
 */
object AmountInput {

    /**
     * Whether a typed amount is actually below zero — a leading minus AND a digit
     * that makes it worth something.
     *
     * The minus alone is not enough: "-0" and "-0,00" are zero, and refusing them
     * as "negative" tells the user their zero balance is illegal. Written as a
     * magnitude test rather than a numeric parse because it has to answer for
     * amounts that do NOT parse — "-1.500" is refused as ambiguous, yet its sign
     * is still knowable, which is what lets the caller report the sign instead of
     * the separator.
     *
     * [trimmed] is expected to already have surrounding whitespace removed by the
     * caller — this function only inspects the sign and digits.
     */
    fun isNegative(trimmed: String): Boolean =
        trimmed.startsWith("-") && trimmed.any { it in '1'..'9' }

    /**
     * A single separator with exactly three digits behind it and digits in front —
     * "1.500", "1,500", "25.000".
     *
     * Unresolvable by rule: it is grouping in one convention and a decimal in the
     * other, and both conventions are in use by this app's audience. Two digits
     * ("1,50") or one ("1,5") are not affected — no convention groups by fewer
     * than three.
     */
    fun isAmbiguousGrouping(value: String): Boolean =
        ambiguousGroupingPattern.matches(value)

    /**
     * Parses an amount the user typed, accepting both decimal separators because
     * this app's audience writes "1.000,50" as readily as "1000.50" — and
     * REFUSING the one shape where that same fact makes the answer unknowable,
     * "1.500".
     *
     * Returns null rather than throwing: an unparseable amount is a form the user
     * has not finished, not an error to report. A refused amount reads the same
     * way to the caller, which is the point — the button stays disabled and the
     * user types again.
     */
    fun toDecimalOrNull(value: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null

        val lastComma = trimmed.lastIndexOf(',')
        val lastDot = trimmed.lastIndexOf('.')
        val normalized = when {
            // Both separators present: THE LAST ONE IS THE DECIMAL POINT, whichever
            // it is, and the other is grouping. Reading a dot as always-grouping
            // would silently misread "1,234.56" — ordinary US formatting — as
            // 1.23456, a value a thousand times too small that every downstream
            // check would then accept as a real amount.
            lastComma >= 0 && lastDot >= 0 ->
                if (lastComma > lastDot) {
                    trimmed.replace(".", "").replace(',', '.')
                } else {
                    trimmed.replace(",", "")
                }
            // A LONE separator with exactly three digits after it is REFUSED, not
            // guessed at. Half this app's audience reads "1.500" as one thousand
            // five hundred, the other half as one and a half — reading it as a
            // decimal is a thousand-fold understatement that would be accepted
            // downstream, confirmed, and visible nowhere.
            //
            // Refusing is the policy the rest of this function already follows:
            // "1.2.3.4" and "1,2.3,4" return null rather than inventing a reading.
            // The submit button stays disabled, the user retypes with a decimal,
            // and their actual intent is known instead of assumed. Guessing on
            // money is how you get it wrong quietly.
            isAmbiguousGrouping(trimmed) -> return null
            lastComma >= 0 -> trimmed.replace(',', '.')
            else -> trimmed
        }
        // Rejected here rather than by the BigDecimal parser so the caller never
        // has to catch: a single leading sign, digits, and at most one decimal
        // point.
        val valid = amountPattern.matches(normalized)
        return if (valid) normalized else null
    }

    // Compiled once. Callers may read this on every recomposition, and a Regex
    // built inside the function would be recompiled on each keystroke.
    private val amountPattern = Regex("""^-?\d+(\.\d+)?$""")
    private val ambiguousGroupingPattern = Regex("""^-?\d+[.,]\d{3}$""")
}

/** Ungrouped goal and installment fields accept arbitrary fractional precision. */
fun parsePositiveAmount(raw: String): BigDecimal? {
    val clean = raw.trim().replace(',', '.')
    if (clean.isEmpty()) return null
    return runCatching { BigDecimal.parseString(clean) }.getOrNull()?.takeIf { it > BigDecimal.ZERO }
}
