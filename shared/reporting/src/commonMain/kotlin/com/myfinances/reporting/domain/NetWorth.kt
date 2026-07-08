package com.myfinances.reporting.domain

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money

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
 * The result of [NetWorthService.compute]: [total] sums every priced [contributions]
 * entry; accounts that could not be priced are listed in [unpriced] instead of being
 * folded into [total].
 */
data class NetWorthResult(
    val total: Money,
    val contributions: List<AccountContribution>,
    val unpriced: List<UnpricedAccount>,
)
