package com.myfinances.exchange.domain

import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate

/**
 * Thrown by [ExchangeRateService.convert] when no exchange rate quote is
 * available on or before the requested [onDate] for the given [sourceId]
 * and currency pair.
 */
class NoRateAvailableException(
    val sourceId: String,
    val base: CurrencyCode,
    val quote: CurrencyCode,
    val onDate: LocalDate,
) : Exception(
    "No exchange rate available for source='$sourceId', " +
        "${base.value}→${quote.value} on or before $onDate"
)
