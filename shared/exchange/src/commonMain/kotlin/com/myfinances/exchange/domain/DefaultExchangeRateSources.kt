package com.myfinances.exchange.domain

/**
 * Seeds a sensible default set of [ExchangeRateSource]s for the Venezuelan
 * multi-rate context (v1).
 *
 * Sources: BCV (official), Paralelo (street/parallel), Binance USDT (crypto),
 * EUR BCV (Euro official rate from BCV).
 */
object DefaultExchangeRateSources {

    private const val BCV_ID = "default-bcv"
    private const val EUR_BCV_ID = "default-eur-bcv"

    /**
     * The sources that publish the official rate. The BCV is two feeds (USD and EUR against
     * VES), so "the official rate for a pair" has to look in both. Parallel-market and
     * stablecoin prices are deliberately not here: they are never offered as a default.
     */
    val OFFICIAL_IDS: Set<String> = setOf(BCV_ID, EUR_BCV_ID)

    fun all(): List<ExchangeRateSource> = listOf(
        ExchangeRateSource(
            id = BCV_ID,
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
            id = EUR_BCV_ID,
            name = "EUR BCV",
            note = "Tasa EUR/VES oficial del Banco Central de Venezuela",
        ),
    )
}
