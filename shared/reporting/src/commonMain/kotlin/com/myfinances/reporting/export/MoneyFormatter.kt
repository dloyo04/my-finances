package com.myfinances.reporting.export

import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.money.CurrencyDefinition
import com.myfinances.money.Money

/**
 * Formats [Money] for report export using `:shared:money`'s [CurrencyDefinition] catalog —
 * per-currency symbol and decimal places, never hand-rolled.
 */
object MoneyFormatter {

    /** e.g. "$ 1234.50" for USD, "Bs. 1234.5000" for a currency with 4 decimal places. */
    fun format(money: Money): String {
        val definition = CurrencyDefinition.forCode(money.currency.value)
        val rounded = money.amount.roundToDigitPositionAfterDecimalPoint(
            definition.decimalPlaces.toLong(),
            RoundingMode.ROUND_HALF_TO_EVEN,
        )
        val expanded = rounded.toStringExpanded()
        val withDecimals = padDecimals(expanded, definition.decimalPlaces)
        return "${definition.symbol} $withDecimals"
    }

    /** Plain numeric string (no symbol) at the currency's own decimal places — for CSV cells. */
    fun formatPlain(money: Money): String {
        val definition = CurrencyDefinition.forCode(money.currency.value)
        val rounded = money.amount.roundToDigitPositionAfterDecimalPoint(
            definition.decimalPlaces.toLong(),
            RoundingMode.ROUND_HALF_TO_EVEN,
        )
        return padDecimals(rounded.toStringExpanded(), definition.decimalPlaces)
    }

    private fun padDecimals(expanded: String, decimalPlaces: Int): String {
        if (decimalPlaces <= 0) return expanded.substringBefore('.')
        return if ('.' in expanded) {
            val (whole, decimals) = expanded.split('.', limit = 2)
            "$whole.${decimals.padEnd(decimalPlaces, '0').take(decimalPlaces)}"
        } else {
            "$expanded.${"0".repeat(decimalPlaces)}"
        }
    }
}
