package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Pure, stateless exchange rate service.
 *
 * Operates on a caller-provided list of [ExchangeRateQuote]s; performs no I/O.
 * All division uses a [INVERSE_MODE] with 12 decimal places (half-even) to
 * avoid precision loss when computing reciprocal rates.
 */
class ExchangeRateService {

    companion object {
        /**
         * DecimalMode used for reciprocal (inverse) rate computation.
         * 12 decimal places, half-even rounding. Shared with [CrossRate] so a flipped
         * quote and an inverted lookup agree to the last digit.
         */
        internal val INVERSE_MODE = DecimalMode(
            decimalPrecision = 20,
            roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 12L,
        )

        /**
         * DecimalMode used when multiplying a Money amount by a rate.
         * 8 decimal places, half-even rounding (matches Money's internal precision).
         */
        private val MULTIPLY_MODE = DecimalMode(
            decimalPrecision = 20,
            roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 8L,
        )
    }

    /**
     * Returns the most recent [BigDecimal] rate for the given [sourceId],
     * [base]→[quote] pair, with [effectiveDate] ≤ [onDate].
     *
     * If no direct quote exists but the reciprocal pair ([quote]→[base]) is
     * found, returns `1 / reciprocalRate` computed with [INVERSE_MODE] (12dp).
     *
     * Returns `null` if no usable quote is found in either direction.
     */
    fun rateOn(
        quotes: List<ExchangeRateQuote>,
        sourceId: String,
        base: CurrencyCode,
        quote: CurrencyCode,
        onDate: LocalDate,
    ): BigDecimal? {
        // Try direct pair first
        val direct = quotes
            .filter { it.sourceId == sourceId && it.baseCurrency == base && it.quoteCurrency == quote && it.effectiveDate <= onDate }
            .maxByOrNull { it.effectiveDate }

        if (direct != null) return direct.rate

        // Try reciprocal pair and invert
        val reciprocal = quotes
            .filter { it.sourceId == sourceId && it.baseCurrency == quote && it.quoteCurrency == base && it.effectiveDate <= onDate }
            .maxByOrNull { it.effectiveDate }

        return reciprocal?.let { BigDecimal.ONE.divide(it.rate, INVERSE_MODE) }
    }

    /**
     * Converts [money] to [toCurrency] using the rate from [sourceId] on [onDate].
     *
     * If [money.currency] == [toCurrency], returns [money] unchanged.
     *
     * @throws NoRateAvailableException if no rate is available for the pair on or before [onDate].
     */
    fun convert(
        quotes: List<ExchangeRateQuote>,
        money: Money,
        toCurrency: CurrencyCode,
        sourceId: String,
        onDate: LocalDate,
    ): Money {
        if (money.currency == toCurrency) return money

        val rate = rateOn(quotes, sourceId, money.currency, toCurrency, onDate)
            ?: throw NoRateAvailableException(sourceId, money.currency, toCurrency, onDate)

        val converted = money.amount.multiply(rate, MULTIPLY_MODE)
        return Money(converted, toCurrency)
    }

    /**
     * Returns the most recent [ExchangeRateQuote] for the given [sourceId]
     * and [base]→[quote] pair, regardless of date.
     *
     * Returns `null` if no matching quote exists.
     */
    fun latest(
        quotes: List<ExchangeRateQuote>,
        sourceId: String,
        base: CurrencyCode,
        quote: CurrencyCode,
    ): ExchangeRateQuote? =
        quotes
            .filter { it.sourceId == sourceId && it.baseCurrency == base && it.quoteCurrency == quote }
            .maxByOrNull { it.effectiveDate }

    /**
     * Returns the newest rate between [a] and [b] published by any of [sourceIds], read
     * strong-currency-first, together with the day it was published.
     *
     * Unlike [latest] and [rateOn] this accepts a quote stored in either direction and
     * several sources at once: the caller wants "the official rate for this pair", not the
     * rate of one named feed. A quote stored the other way round is flipped by
     * [CrossRate.oriented], so a stored VES to USD 0.025 reads as 1 USD = 40 VES.
     *
     * Returns `null` when no listed source has a quote for the pair — never a guessed rate.
     */
    fun latestCrossRate(
        quotes: List<ExchangeRateQuote>,
        sourceIds: Set<String>,
        a: CurrencyCode,
        b: CurrencyCode,
    ): DatedCrossRate? =
        quotes
            .filter { quote ->
                quote.sourceId in sourceIds &&
                    ((quote.baseCurrency == a && quote.quoteCurrency == b) ||
                        (quote.baseCurrency == b && quote.quoteCurrency == a))
            }
            .maxByOrNull { it.effectiveDate }
            ?.let { newest ->
                DatedCrossRate(
                    rate = CrossRate.oriented(newest.baseCurrency, newest.quoteCurrency, newest.rate),
                    effectiveDate = newest.effectiveDate,
                )
            }
}
