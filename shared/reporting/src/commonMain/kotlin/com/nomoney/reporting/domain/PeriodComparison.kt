package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.Money

/**
 * Month-over-month or year-over-year comparison between two [ProfitAndLossReport]s.
 *
 * [netChange] = `current.net - previous.net` (requires both reports to share a currency —
 * the caller is responsible for requesting both periods with the same `reportingCurrency`).
 * [netChangePercent] is `null` when [previous]'s net is zero (division by zero is undefined).
 */
data class PeriodComparison(
    val current: ProfitAndLossReport,
    val previous: ProfitAndLossReport,
    val netChange: Money,
    val netChangePercent: BigDecimal?,
)
