package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode

/**
 * Pure domain service that compares two exchange rates (e.g. BCV vs Paralelo)
 * and reports their signed percentage difference. Performs no I/O.
 */
class RateComparisonService {

    companion object {
        /** DecimalMode used for the percentage-difference division. 12dp, half-even. */
        private val COMPARISON_MODE = DecimalMode(
            decimalPrecision = 20,
            roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 12L,
        )
        private val HUNDRED = BigDecimal.parseString("100")
    }

    /**
     * Returns the signed percentage difference of [compared] relative to [base]:
     * `((compared - base) / base) * 100`.
     *
     * A positive result means [compared] is higher than [base]; negative means lower.
     *
     * @throws IllegalArgumentException if [base] is not strictly positive.
     */
    fun percentageDifference(base: BigDecimal, compared: BigDecimal): BigDecimal {
        require(base > BigDecimal.ZERO) { "base rate must be positive, got: $base" }
        return compared.subtract(base, COMPARISON_MODE)
            .divide(base, COMPARISON_MODE)
            .multiply(HUNDRED, COMPARISON_MODE)
    }

    /**
     * Compares two [ExchangeRateQuote]s for the same currency pair, returning
     * the signed percentage difference of [compared]'s rate relative to [base]'s rate.
     *
     * @throws IllegalArgumentException if the quotes are not for the same base/quote pair.
     */
    fun compare(base: ExchangeRateQuote, compared: ExchangeRateQuote): BigDecimal {
        require(base.baseCurrency == compared.baseCurrency && base.quoteCurrency == compared.quoteCurrency) {
            "Cannot compare quotes for different currency pairs: " +
                "${base.baseCurrency}/${base.quoteCurrency} vs ${compared.baseCurrency}/${compared.quoteCurrency}"
        }
        return percentageDifference(base.rate, compared.rate)
    }
}
