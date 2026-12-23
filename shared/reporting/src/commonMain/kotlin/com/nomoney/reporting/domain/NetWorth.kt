package com.nomoney.reporting.domain

import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

/**
 * One live account's signed contribution to net worth, already converted to the
 * consolidation currency.
 */
data class AccountContribution(
    val accountId: String,
    val accountName: String,
    val amount: Money,
)

/**
 * A live account excluded from the net-worth total because no exchange-rate quote
 * covers its currency for the requested source and date. Surfaced explicitly so the
 * gap is visible rather than the account being silently dropped or misconverted.
 */
data class UnpricedAccount(
    val accountId: String,
    val accountName: String,
    val currency: CurrencyCode,
)

/**
 * [cashTotal] sums priced account contributions, including non-liquid accounts. [total]
 * adjusts it by base-currency debt positions only. Positions in other currencies remain
 * visible in [debtPositions] and are never implicitly converted; [unpriced] lists accounts
 * excluded for lack of an exchange quote.
 */
data class NetWorthResult(
    val total: Money,
    val contributions: List<AccountContribution>,
    val unpriced: List<UnpricedAccount>,
    val cashTotal: Money = total,
    val debtPositions: Map<CurrencyCode, DebtPositionTotals> = emptyMap(),
)
