package com.nomoney.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode

/** Caller selects eligible quotes. Keep preview rounding separate from frozen ledger rates. */
data class VesQuoteTable(
    val bcvUsd: BigDecimal? = null,
    val bcvEur: BigDecimal? = null,
    val usdt: BigDecimal? = null,
) {
    fun vesPerUnit(code: String): BigDecimal? = when (code) {
        "VES" -> BigDecimal.ONE
        "USD" -> bcvUsd
        "EUR" -> bcvEur
        "USDT" -> usdt
        else -> null
    }?.takeIf { it > BigDecimal.ZERO }

    fun convert(amount: BigDecimal, from: String, to: String, mode: DecimalMode): BigDecimal? {
        if (from == to) return amount
        val source = vesPerUnit(from) ?: return null
        val target = vesPerUnit(to) ?: return null
        return (amount * source).divide(target, mode)
    }
}
