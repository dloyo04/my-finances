package com.myfinances.reporting.domain

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * The full dashboard snapshot for a [from]..[to] period, in a single [reportingCurrency].
 *
 * Entries/postings denominated in a different currency than [reportingCurrency] are converted
 * via [com.myfinances.exchange.domain.ExchangeRateService] before being folded into
 * [totalIncome], [totalExpenses], [netSavings], and [cashFlow]. Individual [accountBalances]
 * keep each account's own native currency (a balance never needs cross-currency arithmetic on
 * its own), but [totalBalance] converts every balance into [reportingCurrency] before summing.
 *
 * If a quote is missing for a given entry/account's currency pair on the relevant date, that
 * entry/account is EXCLUDED from the affected total rather than silently zeroed or crashing the
 * whole report — its id is recorded in [skippedEntryIds]/[skippedAccountIds] so the caller can
 * surface a partial-conversion warning instead of trusting a silently incomplete number.
 */
data class DashboardSummary(
    val from: LocalDate,
    val to: LocalDate,
    val reportingCurrency: CurrencyCode,
    val totalIncome: Money,
    val totalExpenses: Money,
    val netSavings: Money,
    val accountBalances: List<AccountBalance>,
    val totalBalance: Money,
    val cashFlow: Money,
    val skippedEntryIds: List<String> = emptyList(),
    val skippedAccountIds: List<String> = emptyList(),
)
