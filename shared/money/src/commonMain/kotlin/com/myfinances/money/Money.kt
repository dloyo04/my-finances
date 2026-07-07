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
     * Divides this amount by [divisor] (e.g. splitting a bill across N people).
     * Result retains the same currency and 8dp internal precision.
     * @throws IllegalArgumentException if [divisor] is zero.
     */
    fun divideBy(divisor: BigDecimal): Money {
        require(divisor != BigDecimal.ZERO) { "Cannot divide money by zero" }
        return Money(amount.divide(divisor, INTERNAL_MODE), currency)
    }

    /**
     * Returns [rate] percent of this amount (e.g. a 20% tip on a bill).
     * Result retains the same currency and 8dp internal precision.
     */
    fun percentage(rate: BigDecimal): Money =
        multiplyByRate(rate.divide(BigDecimal.parseString("100"), INTERNAL_MODE))

    /**
     * Returns a copy rounded to the currency's defined decimal places using HALF_EVEN.
     * Use only for display; never persist the rounded value as truth.
     */
    fun roundToDisplay(): Money {
        val dp = CurrencyDefinition.forCode(currency.value).decimalPlaces
        return Money(amount.roundToDigitPositionAfterDecimalPoint(dp.toLong(), RoundingMode.ROUND_HALF_TO_EVEN), currency)
    }

    /**
     * Human-readable string: "<CurrencyCode> <amount-dp>".
     * Always uses half-even rounding at the currency's defined decimal places for display.
     */
    fun toDisplayString(): String {
        val dp = CurrencyDefinition.forCode(currency.value).decimalPlaces
        val rounded = amount.roundToDigitPositionAfterDecimalPoint(dp.toLong(), RoundingMode.ROUND_HALF_TO_EVEN)
        val formatted = rounded.toStringExpanded()
        val withDecimal = if (dp > 0) {
            if ('.' in formatted) {
                val parts = formatted.split('.')
                val decimals = parts[1].padEnd(dp, '0').take(dp)
                "${parts[0]}.$decimals"
            } else {
                val zeros = "0".repeat(dp)
                "$formatted.$zeros"
            }
        } else {
            formatted.split('.')[0]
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
