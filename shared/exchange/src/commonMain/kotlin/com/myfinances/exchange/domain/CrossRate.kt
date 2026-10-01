package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * An exchange rate between two currencies, always read strong-currency-first: one unit of
 * [strong] buys [weakPerStrong] units of [weak] ("1 USD = 38.50 Bs.").
 *
 * Stored quotes may point either way (the source publishes USD to VES, a user may have typed
 * VES to USD), so this type is what normalises them for display and for conversion. Converting
 * through it is what makes the amount a user is shown before saving the same amount that gets
 * frozen on the transfer.
 *
 * Invariants:
 * - [weakPerStrong] must be strictly positive.
 * - [strong] and [weak] must be different currencies.
 */
class CrossRate(
    val strong: CurrencyCode,
    val weak: CurrencyCode,
    val weakPerStrong: BigDecimal,
) {
    init {
        require(weakPerStrong > BigDecimal.ZERO) {
            "Cross rate must be positive, got: $weakPerStrong"
        }
        require(strong != weak) {
            "strong and weak currencies must differ: both are $strong"
        }
    }

    /**
     * Converts [amount] to the other side of the pair.
     *
     * The result keeps [Money]'s internal precision; rounding is a display concern.
     *
     * @throws IllegalArgumentException if [amount] is in neither [strong] nor [weak].
     */
    fun convert(amount: Money): Money = when (amount.currency) {
        strong -> Money(amount.multiplyByRate(weakPerStrong).amount, weak)
        weak -> Money(amount.divideBy(weakPerStrong).amount, strong)
        else -> throw IllegalArgumentException(
            "Cannot convert ${amount.currency}: this rate is between $strong and $weak",
        )
    }

    override fun equals(other: Any?): Boolean =
        other is CrossRate &&
            strong == other.strong &&
            weak == other.weak &&
            weakPerStrong.compareTo(other.weakPerStrong) == 0

    // The rate stays out of the hash so numerically equal rates always hash alike, whatever
    // scale the arithmetic that produced them left behind.
    override fun hashCode(): Int = 31 * strong.hashCode() + weak.hashCode()

    override fun toString(): String = "CrossRate(1 $strong = ${weakPerStrong.toStringExpanded()} $weak)"

    companion object {

        /**
         * Builds the strong-first rate for a quote of "1 [base] = [rate] [quote]".
         *
         * The strong side is whichever currency is worth more: a quote of at least one keeps
         * [base] first, a quote below one is read the other way round through its reciprocal.
         * Comparing against one avoids a currency ranking table, and it also works for a rate
         * the user typed by hand.
         */
        fun oriented(base: CurrencyCode, quote: CurrencyCode, rate: BigDecimal): CrossRate {
            // Checked here because the reciprocal below would divide by zero before the
            // constructor ever got to refuse it.
            require(rate > BigDecimal.ZERO) { "Cross rate must be positive, got: $rate" }
            return if (rate >= BigDecimal.ONE) {
                CrossRate(strong = base, weak = quote, weakPerStrong = rate)
            } else {
                CrossRate(
                    strong = quote,
                    weak = base,
                    weakPerStrong = BigDecimal.ONE.divide(rate, ExchangeRateService.INVERSE_MODE),
                )
            }
        }
    }
}

/** The newest official [rate] found for a pair, with the date it was published. */
data class DatedCrossRate(
    val rate: CrossRate,
    val effectiveDate: LocalDate,
)
