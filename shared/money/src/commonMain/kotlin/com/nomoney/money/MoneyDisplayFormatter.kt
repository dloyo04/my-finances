package com.nomoney.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode

/**
 * Renders a [Money] value into display-ready [FormattedMoney] parts (sign, symbol,
 * grouped amount) using the currency's own decimal places and HALF_EVEN rounding.
 * Pure and side-effect-free: no locale API, no UI types. Independent of
 * [Money.toDisplayString] and `:shared:reporting`'s `MoneyFormatter` — both keep
 * their own contracts and tests untouched.
 */
object MoneyDisplayFormatter {

    fun compact(money: Money, privacyHidden: Boolean = false): String {
        val formatted = format(money)
        if (privacyHidden) return "${formatted.symbol} •••"
        val sign = if (formatted.sign == MoneySign.NEGATIVE) "−" else ""
        return "$sign${formatted.symbol} ${formatted.amount}"
    }

    fun format(money: Money): FormattedMoney {
        val definition = CurrencyDefinition.forCode(money.currency.value)
        val magnitude = money.amount.abs()
        val rounded = magnitude.roundToDigitPositionAfterDecimalPoint(
            definition.decimalPlaces.toLong(),
            RoundingMode.ROUND_HALF_TO_EVEN,
        )
        val expanded = rounded.toStringExpanded()
        val amount = if (definition.decimalPlaces <= 0) {
            groupThousands(expanded.substringBefore('.'))
        } else if ('.' in expanded) {
            val (whole, fraction) = expanded.split('.', limit = 2)
            val paddedFraction = fraction.padEnd(definition.decimalPlaces, '0').take(definition.decimalPlaces)
            "${groupThousands(whole)}.$paddedFraction"
        } else {
            "${groupThousands(expanded)}.${"0".repeat(definition.decimalPlaces)}"
        }
        val sign = when {
            money.amount.compareTo(BigDecimal.ZERO) > 0 -> MoneySign.POSITIVE
            money.amount.compareTo(BigDecimal.ZERO) < 0 -> MoneySign.NEGATIVE
            else -> MoneySign.NONE
        }
        return FormattedMoney(sign = sign, symbol = definition.symbol, amount = amount)
    }

    /** Groups a pure positive digit string into 3s from the right, joined by `,`. */
    private fun groupThousands(digits: String): String {
        if (digits.length <= 3) return digits
        val head = digits.length % 3
        val sb = StringBuilder()
        if (head != 0) {
            sb.append(digits, 0, head)
            sb.append(',')
        }
        var i = head
        while (i < digits.length) {
            sb.append(digits, i, i + 3)
            if (i + 3 < digits.length) sb.append(',')
            i += 3
        }
        return sb.toString()
    }
}
