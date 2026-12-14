package com.myfinances.exchange.sync

import kotlinx.serialization.Serializable

/**
 * Wire-format DTO for a single quote from `https://ve.dolarapi.com`.
 *
 * Example response:
 * ```json
 * {"moneda": "USD", "fuente": "oficial", "nombre": "Dólar", "compra": null,
 *  "venta": null, "promedio": 38.10, "fechaActualizacion": "2026-07-03T00:00:00-04:00"}
 * ```
 *
 * `compra`/`venta`/`promedio` are deserialized as [String], not `Double`: the
 * client's `Json { isLenient = true }` config lets kotlinx.serialization decode a
 * bare JSON number token into a `String` field, preserving the exact decimal text
 * from the wire. Reading them as `Double` first (then re-stringifying to build a
 * [com.ionspin.kotlin.bignum.decimal.BigDecimal]) would round-trip the rate
 * through IEEE-754 binary floating point, which can silently corrupt the exact
 * decimal value (e.g. `38.10` -> `38.099999999999994`) before it's ever recorded.
 *
 * Kept private to the `androidMain` `sync` package — never leaks past
 * [KtorExchangeRateNetworkAdapter] into commonMain or use-case code.
 */
@Serializable
internal data class DolarApiQuoteDto(
    val moneda: String,
    val fuente: String,
    val nombre: String,
    val compra: String? = null,
    val venta: String? = null,
    val promedio: String,
    val fechaActualizacion: String,
)

/**
 * Wire-format DTO for CriptoYa Binance P2P USDT/VES (`https://criptoya.com/api/binancep2p/usdt/ves/1`).
 * Prices stay as exact decimal [String]s to avoid IEEE-754 floating-point drift before [com.ionspin.kotlin.bignum.decimal.BigDecimal].
 */
@Serializable
internal data class CriptoYaQuoteDto(
    val ask: String? = null,
    val totalAsk: String? = null,
    val bid: String? = null,
    val totalBid: String? = null,
    val time: Long? = null,
)
