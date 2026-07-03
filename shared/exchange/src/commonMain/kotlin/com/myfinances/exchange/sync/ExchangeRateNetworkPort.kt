package com.myfinances.exchange.sync

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate

/**
 * A single quote fetched from a remote exchange-rate source, already mapped
 * to this project's domain vocabulary (source id + currency pair + rate).
 *
 * Deliberately NOT the same type as [com.myfinances.exchange.domain.ExchangeRateQuote]:
 * it carries no `id` (assigned by the caller at record time) and exists purely
 * to cross the network-adapter boundary without leaking transport-specific
 * DTO/JSON types into commonMain.
 */
data class FetchedQuote(
    val sourceId: String,
    val baseCurrency: CurrencyCode,
    val quoteCurrency: CurrencyCode,
    val rate: BigDecimal,
    val effectiveDate: LocalDate,
)

/**
 * Port for fetching current exchange-rate quotes from a remote source.
 *
 * The `androidMain` actual implementation is Ktor-based (see
 * `KtorExchangeRateNetworkAdapter`); commonMain only sees this interface and
 * the plain [FetchedQuote] data class.
 */
interface ExchangeRateNetworkPort {

    /**
     * Fetches all currently-supported quotes (BCV, Paralelo, Binance-USDT proxy,
     * EUR BCV). Returns [Result.failure] on any network/parsing error instead of
     * throwing, so callers can decide retry policy.
     */
    suspend fun fetchQuotes(): Result<List<FetchedQuote>>
}
