package com.nomoney.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * A single dated exchange rate quote from a named [ExchangeRateSource].
 *
 * Records the price of 1 unit of [baseCurrency] expressed in [quoteCurrency]
 * on [effectiveDate].
 *
 * Invariants:
 * - [rate] must be strictly positive (> 0).
 * - [baseCurrency] must differ from [quoteCurrency].
 */
data class ExchangeRateQuote(
    val id: String,
    val sourceId: String,
    val baseCurrency: CurrencyCode,
    val quoteCurrency: CurrencyCode,
    val rate: BigDecimal,
    val effectiveDate: LocalDate,
    val actualSourceId: String? = null,
    val verifiedAt: Instant? = null,
) {
    init {
        require(rate > BigDecimal.ZERO) {
            "Exchange rate must be positive, got: $rate"
        }
        require(baseCurrency != quoteCurrency) {
            "baseCurrency and quoteCurrency must differ: both are $baseCurrency"
        }
    }
}
