package com.myfinances.reporting.domain

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * The full dashboard snapshot for a [from]..[to] period, in a single [reportingCurrency].
 *
 * All monetary totals ([totalIncome], [totalExpenses], [netSavings], [totalBalance], [cashFlow])
 * are computed only from data already denominated in [reportingCurrency] — this service performs
 * NO currency conversion (that is `:shared:exchange`'s concern). Individual [accountBalances]
 * keep each account's own native currency, since a balance never needs cross-currency arithmetic.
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
)
