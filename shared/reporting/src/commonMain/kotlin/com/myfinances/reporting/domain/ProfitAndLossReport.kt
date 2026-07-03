package com.myfinances.reporting.domain

import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Income statement for a [from]..[to] period, in a single reporting currency.
 *
 * Entries in another currency are converted before aggregation; [skippedEntryIds] lists any
 * entries excluded because no exchange rate quote was available for their currency pair/date.
 */
data class ProfitAndLossReport(
    val from: LocalDate,
    val to: LocalDate,
    val totalIncome: Money,
    val totalExpenses: Money,
    val net: Money,
    val incomeByCategory: List<CategoryBreakdownEntry>,
    val expensesByCategory: List<CategoryBreakdownEntry>,
    val skippedEntryIds: List<String> = emptyList(),
)
