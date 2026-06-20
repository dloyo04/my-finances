package com.myfinances.exchange.domain

/**
 * Seeds a sensible default set of [ExchangeRateSource]s for the Venezuelan
 * multi-rate context (v1).
 *
 * Sources: BCV (official), Paralelo (street/parallel), Binance USDT (crypto),
 * EUR BCV (Euro official rate from BCV).
 */
object DefaultExchangeRateSources {

    fun all(): List<ExchangeRateSource> = listOf(
        ExchangeRateSource(
            id = "default-bcv",
            name = "BCV",
            note = "Tasa oficial del Banco Central de Venezuela",
        ),
        ExchangeRateSource(
            id = "default-paralelo",
            name = "Paralelo",
            note = "Tasa paralela (mercado no oficial)",
        ),
        ExchangeRateSource(
            id = "default-binance-usdt",
            name = "Binance USDT",
            note = "Precio USDT/VES en Binance P2P",
        ),
        ExchangeRateSource(
            id = "default-eur-bcv",
            name = "EUR BCV",
            note = "Tasa EUR/VES oficial del Banco Central de Venezuela",
        ),
    )
}
