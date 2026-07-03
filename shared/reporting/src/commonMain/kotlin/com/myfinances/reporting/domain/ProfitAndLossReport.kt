package com.myfinances.reporting.domain

import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Income statement for a [from]..[to] period, in a single reporting currency.
 */
data class ProfitAndLossReport(
    val from: LocalDate,
    val to: LocalDate,
    val totalIncome: Money,
    val totalExpenses: Money,
    val net: Money,
    val incomeByCategory: List<CategoryBreakdownEntry>,
    val expensesByCategory: List<CategoryBreakdownEntry>,
)
