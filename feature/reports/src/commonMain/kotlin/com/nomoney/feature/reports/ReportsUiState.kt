package com.nomoney.feature.reports

import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.BalanceForecast
import kotlinx.datetime.LocalDate

enum class ReportKind {
    EXPENSES,
    INCOME,
}

data class ReportSubcategoryRow(
    val categoryId: String,
    val categoryName: String,
    val amount: Money,
    val shareOfParentPercent: Int,
)

data class ReportCategoryTransaction(
    val entryId: String,
    val title: String,
    val date: LocalDate,
    val amount: Money,
)

data class ReportCategorySlice(
    val categoryId: String,
    val categoryName: String,
    val amount: Money,
    val sharePercent: Int,
    /** Normalized [0f..1f] strictly for Canvas sweep angle rendering (never for money math). */
    val sweepFraction: Float,
    val children: List<ReportSubcategoryRow> = emptyList(),
    val transactions: List<ReportCategoryTransaction> = emptyList(),
)

data class HeatmapDayCell(
    val date: LocalDate,
    val dayOfMonth: Int,
    val spent: Money,
    val income: Money,
    /** 0 = no spend, 1 = low, 2 = medium, 3 = high, 4 = peak day. */
    val intensityLevel: Int,
)

data class ReportsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: LocalDate,
    val selectedKind: ReportKind = ReportKind.EXPENSES,
    val debtFilter: DebtFilter = DebtFilter.ALL,
    val selectedCurrency: CurrencyCode = CurrencyCode("USD"),
    val availableCurrencies: List<CurrencyCode> = listOf(CurrencyCode("USD"), CurrencyCode("VES"), CurrencyCode("USDT")),
    val totalIncome: Money = Money.zero(CurrencyCode("USD")),
    val totalExpenses: Money = Money.zero(CurrencyCode("USD")),
    val netFlow: Money = Money.zero(CurrencyCode("USD")),
    /** Percentage delta of the active metric (expenses or income) vs previous month, null when prev == 0. */
    val monthDeltaPercent: Int? = null,
    val slices: List<ReportCategorySlice> = emptyList(),
    val heatmapDays: List<HeatmapDayCell> = emptyList(),
    val leadingEmptyDays: Int = 0,
    val selectedHeatmapDay: HeatmapDayCell? = null,
    val activeProfileLabel: String? = null,
    val forecast: BalanceForecast? = null,
    val errorMessage: String? = null,
)
