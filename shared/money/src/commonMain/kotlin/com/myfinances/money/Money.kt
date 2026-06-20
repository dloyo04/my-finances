package com.myfinances.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode

/**
 * Exact-decimal monetary value.
 *
 * Invariants (R1 from the domain design):
 *  - [amount] is always a [BigDecimal] — never Double or Float.
 *  - Internal precision is up to 8 decimal places.
 *  - Rounding at display time uses HALF_EVEN (banker's rounding).
 *  - Addition and subtraction require matching [currency]; mixing throws
 *    [CurrencyMismatchException].
 */
data class Money(
    val amount: BigDecimal,
    val currency: CurrencyCode,
) : Comparable<Money> {

    companion object {
        /** Decimal mode for internal arithmetic: 8dp, half-even. */
        private val INTERNAL_MODE = DecimalMode(
            decimalPrecision = 20,
            roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 8L,
        )

        /** Decimal mode for display rounding: 2dp, half-even. */
        private val DISPLAY_MODE = DecimalMode(
            decimalPrecision = 20,
            roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 2L,
        )

        fun zero(currency: CurrencyCode): Money =
            Money(BigDecimal.ZERO, currency)
    }

    /**
     * Adds [other] to this value.
     * @throws CurrencyMismatchException if currencies differ.
     */
    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(amount.add(other.amount, INTERNAL_MODE), currency)
    }

    /**
     * Subtracts [other] from this value.
     * @throws CurrencyMismatchException if currencies differ.
     */
    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(amount.subtract(other.amount, INTERNAL_MODE), currency)
    }

    /**
     * Multiplies this amount by [rate] (e.g. an FX rate).
     * Result retains the same currency and 8dp internal precision.
     */
    fun multiplyByRate(rate: BigDecimal): Money =
        Money(amount.multiply(rate, INTERNAL_MODE), currency)

    /**
     * Returns a copy rounded to 2 decimal places using HALF_EVEN.
     * Use only for display; never persist the rounded value as truth.
     */
    fun roundToDisplay(): Money =
        Money(amount.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_TO_EVEN), currency)

    /**
     * Human-readable string: "<CurrencyCode> <amount-2dp>".
     * Always uses half-even rounding at 2dp for display.
     */
    fun toDisplayString(): String {
        val rounded = amount.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_TO_EVEN)
        val formatted = rounded.toStringExpanded()
        // Ensure 2 decimal places in output
        val withDecimal = if ('.' in formatted) {
            val parts = formatted.split('.')
            val decimals = parts[1].padEnd(2, '0').take(2)
            "${parts[0]}.$decimals"
        } else {
            "$formatted.00"
        }
        return "${currency.value} $withDecimal"
    }

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return amount.compareTo(other.amount)
    }

    private fun requireSameCurrency(other: Money) {
        if (currency != other.currency) throw CurrencyMismatchException(currency, other.currency)
    }
}
