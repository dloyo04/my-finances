package com.myfinances.feature.rates

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal

enum class ConverterField(
    val code: String,
    val symbol: String,
    val shortLabel: String,
    val displayName: String,
    val sourceLabel: String,
) {
    USD(code = "USD", symbol = "$", shortLabel = "USD", displayName = "Dólares (BCV)", sourceLabel = "BCV $"),
    VES(code = "VES", symbol = "Bs.", shortLabel = "VES", displayName = "Bolívares", sourceLabel = "VES"),
    EUR(code = "EUR", symbol = "€", shortLabel = "EUR", displayName = "Euros (BCV)", sourceLabel = "BCV €"),
    USDT(code = "USDT", symbol = "₮", shortLabel = "USDT", displayName = "Tether (P2P)", sourceLabel = "P2P ₮"),
}

@Immutable
data class PagoMovilProfile(
    val id: String,
    val alias: String,
    val bank: String,
    val phone: String,
    val documentId: String,
)

@Immutable
data class LiveRatesSnapshot(
    val bcvUsd: BigDecimal? = null,
    val bcvEur: BigDecimal? = null,
    val usdt: BigDecimal? = null,
    val lastDate: String? = null,
) {
    val bcvUsdFormatted: String? get() = bcvUsd?.formatTwoDecimals()
    val bcvEurFormatted: String? get() = bcvEur?.formatTwoDecimals()
    val usdtFormatted: String? get() = usdt?.formatTwoDecimals()
}

@Immutable
data class ConverterUiState(
    val rates: LiveRatesSnapshot = LiveRatesSnapshot(),
    val fromCurrency: ConverterField = ConverterField.USD,
    val toCurrency: ConverterField = ConverterField.VES,
    /** Raw expression entered on the calculator keypad (e.g. `"12.5+8"`). */
    val expressionText: String = "10",
    /** Evaluated numeric value of [expressionText] formatted cleanly. */
    val evaluatedInputText: String = "10",
    val outputText: String = "",
    /** Always-available Bs. equivalent for Pago Móvil sharing. */
    val vesEquivalentText: String = "",
    val unitRateText: String? = null,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
)

internal fun BigDecimal.formatTwoDecimals(): String {
    val rounded = roundToDigitPositionAfterDecimalPoint(
        digitPosition = 2,
        roundingMode = com.ionspin.kotlin.bignum.decimal.RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
    )
    val plain = rounded.toPlainString()
    val dot = plain.indexOf('.')
    return when {
        dot < 0 -> "$plain.00"
        plain.length - dot - 1 == 1 -> "${plain}0"
        plain.length - dot - 1 > 2 -> plain.substring(0, dot + 3)
        else -> plain
    }
}
