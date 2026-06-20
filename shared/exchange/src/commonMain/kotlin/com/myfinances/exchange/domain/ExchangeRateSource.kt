package com.myfinances.exchange.domain

import kotlinx.datetime.LocalDate

/**
 * Master entity representing a named source of exchange rate data
 * (e.g. "BCV", "Paralelo", "Binance USDT").
 *
 * Supports soft-delete via [archivedAt].
 *
 * Invariant: [name] must not be blank.
 */
data class ExchangeRateSource(
    val id: String,
    val name: String,
    val note: String? = null,
    val archivedAt: LocalDate? = null,
) {
    init {
        require(name.isNotBlank()) { "ExchangeRateSource name must not be blank" }
    }
}
