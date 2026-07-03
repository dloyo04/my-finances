package com.myfinances.reporting.domain

import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * One bucket of a cash-flow report: the net movement of money on/around [date].
 *
 * [date] is the bucket's anchor (the bucket's first day for WEEKLY/MONTHLY intervals).
 * [runningBalance] accumulates [netChange] starting from the caller-supplied opening balance
 * (see [CashFlowService.getCashFlow]'s `openingBalance` parameter) — this service performs no
 * I/O, so the true pre-period balance must be supplied by the caller if it matters.
 */
data class CashFlowEntry(
    val date: LocalDate,
    val inflows: Money,
    val outflows: Money,
    val netChange: Money,
    val runningBalance: Money,
)
