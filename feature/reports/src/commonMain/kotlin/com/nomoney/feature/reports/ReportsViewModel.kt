package com.nomoney.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.matchesDebtFilter
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.repository.ProfileRepository
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.CashFlowInterval
import com.nomoney.reporting.domain.CashFlowService
import com.nomoney.reporting.domain.CategoryBreakdownEntry
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class ReportsViewModel(
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val profileRepository: ProfileRepository,
    private val activeProfileConfig: ActiveProfileConfig,
    private val baseCurrencyConfig: BaseCurrencyConfig,
    private val profitAndLossService: ProfitAndLossService,
    private val cashFlowService: CashFlowService,
    private val debtRepository: DebtRepository? = null,
    private val balanceForecastLoader: BalanceForecastLoader? = null,
) : ViewModel() {

    private companion object {
        val RATIO_MODE = DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED = BigDecimal.fromInt(100)
        val QUARTER = BigDecimal.parseString("0.25")
        val HALF = BigDecimal.parseString("0.50")
        val THREE_QUARTERS = BigDecimal.parseString("0.75")
    }

    private val initialMonth: LocalDate = run {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        LocalDate(today.year, today.month, 1)
    }

    private val _state = MutableStateFlow(
        ReportsUiState(
            selectedMonth = initialMonth,
            selectedCurrency = baseCurrencyConfig.baseCurrency,
            totalIncome = Money.zero(baseCurrencyConfig.baseCurrency),
            totalExpenses = Money.zero(baseCurrencyConfig.baseCurrency),
            netFlow = Money.zero(baseCurrencyConfig.baseCurrency),
        ),
    )
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val current = _state.value
        val monthStart = current.selectedMonth
        val monthEnd = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
        val currency = current.selectedCurrency
        val kind = current.selectedKind

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val activeProfileId = activeProfileConfig.activeProfileId
                val allAccounts = accountRepository.getAll().first()
                val scopedAccountIds = if (activeProfileId == null) {
                    null
                } else {
                    allAccounts.filter { it.profileId == activeProfileId }.map { it.id }.toSet()
                }
                val profileName = activeProfileId?.let { id ->
                    profileRepository.getActive().first().firstOrNull { it.id == id }?.name
                }

                val currenciesFound = (
                    listOf(baseCurrencyConfig.baseCurrency, CurrencyCode("USD"), CurrencyCode("VES"), CurrencyCode("USDT")) +
                        allAccounts.map { it.currency }
                    ).distinctBy { it.value }

                val allEntries = ledgerEntryRepository.getAll().first()
                val scopedEntries = if (scopedAccountIds == null) {
                    allEntries
                } else {
                    allEntries.filter { entry -> entry.postings.any { it.accountId in scopedAccountIds } }
                }
                val categories = categoryRepository.getAll().first()
                val linkedEntryIds = debtRepository?.observe(activeProfileId)?.first()
                    ?.flatMap { record -> record.links.map { it.movement.ledgerEntryId } }
                    ?.toSet()
                    .orEmpty()

                val report = profitAndLossService.summarize(
                    entries = scopedEntries,
                    categories = categories,
                    from = monthStart,
                    to = monthEnd,
                    reportingCurrency = currency,
                    debtFilter = current.debtFilter,
                    linkedEntryIds = linkedEntryIds,
                )

                val (prevStart, prevEnd) = profitAndLossService.previousMonthRange(monthStart)
                val previousReport = profitAndLossService.summarize(
                    entries = scopedEntries,
                    categories = categories,
                    from = prevStart,
                    to = prevEnd,
                    reportingCurrency = currency,
                    debtFilter = current.debtFilter,
                    linkedEntryIds = linkedEntryIds,
                )

                val activeTotal = when (kind) {
                    ReportKind.EXPENSES -> report.totalExpenses
                    ReportKind.INCOME -> report.totalIncome
                }
                val previousTotal = when (kind) {
                    ReportKind.EXPENSES -> previousReport.totalExpenses
                    ReportKind.INCOME -> previousReport.totalIncome
                }
                val monthDeltaPercent = if (previousTotal.amount > BigDecimal.ZERO) {
                    val diff = activeTotal.amount - previousTotal.amount
                    diff.multiply(HUNDRED, RATIO_MODE)
                        .divide(previousTotal.amount, RATIO_MODE)
                        .toStringExpanded()
                        .substringBefore('.')
                        .toIntOrNull()
                } else {
                    null
                }

                val targetEntryType = if (kind == ReportKind.EXPENSES) EntryType.EXPENSE else EntryType.INCOME
                val periodMatchingEntries = scopedEntries.filter { entry ->
                    entry.archivedAt == null &&
                        entry.id !in linkedEntryIds &&
                        entry.entryType == targetEntryType &&
                        entry.matchesDebtFilter(current.debtFilter) &&
                        entry.postings.singleOrNull()?.currency == currency &&
                        entry.occurredAt.toLocalDateTime(TimeZone.UTC).date.let { d -> d >= monthStart && d <= monthEnd }
                }

                val rawBreakdown = when (kind) {
                    ReportKind.EXPENSES -> report.expensesByCategory
                    ReportKind.INCOME -> report.incomeByCategory
                }
                val slices = buildSlices(
                    entries = rawBreakdown,
                    total = activeTotal,
                    allCategories = categories,
                    periodEntries = periodMatchingEntries,
                    reportingCurrency = currency,
                )

                val dailyFlow = cashFlowService.bucket(
                    entries = scopedEntries,
                    from = monthStart,
                    to = monthEnd,
                    interval = CashFlowInterval.DAILY,
                    reportingCurrency = currency,
                    accountFilter = scopedAccountIds,
                )

                val maxMetric = dailyFlow.maxOfOrNull { bucket ->
                    if (kind == ReportKind.EXPENSES) bucket.outflows.amount else bucket.inflows.amount
                } ?: BigDecimal.ZERO

                val heatmapCells = dailyFlow.map { bucket ->
                    val metric = if (kind == ReportKind.EXPENSES) bucket.outflows.amount else bucket.inflows.amount
                    val level = when {
                        metric <= BigDecimal.ZERO -> 0
                        maxMetric <= BigDecimal.ZERO -> 0
                        else -> {
                            val ratio = metric.divide(maxMetric, RATIO_MODE)
                            when {
                                ratio >= THREE_QUARTERS -> 4
                                ratio >= HALF -> 3
                                ratio >= QUARTER -> 2
                                else -> 1
                            }
                        }
                    }
                    HeatmapDayCell(
                        date = bucket.date,
                        dayOfMonth = bucket.date.day,
                        spent = bucket.outflows,
                        income = bucket.inflows,
                        intensityLevel = level,
                    )
                }

                val leadingEmpty = (monthStart.dayOfWeek.isoDayNumber - 1).coerceIn(0, 6)
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                val forecast = runCatching { balanceForecastLoader?.invoke(currency, today) }.getOrNull()

                _state.update {
                    it.copy(
                        isLoading = false,
                        availableCurrencies = currenciesFound,
                        totalIncome = report.totalIncome,
                        totalExpenses = report.totalExpenses,
                        netFlow = report.net,
                        monthDeltaPercent = monthDeltaPercent,
                        slices = slices,
                        heatmapDays = heatmapCells,
                        leadingEmptyDays = leadingEmpty,
                        selectedHeatmapDay = heatmapCells.firstOrNull { cell -> cell.intensityLevel == 4 }
                            ?: heatmapCells.lastOrNull { cell -> cell.intensityLevel > 0 },
                        activeProfileLabel = profileName,
                        forecast = forecast,
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "No se pudo calcular el reporte",
                    )
                }
            }
        }
    }

    fun selectKind(kind: ReportKind) {
        if (_state.value.selectedKind == kind) return
        _state.update { it.copy(selectedKind = kind) }
        refresh()
    }

    fun selectDebtFilter(filter: DebtFilter) {
        if (_state.value.debtFilter == filter) return
        _state.update { it.copy(debtFilter = filter) }
        refresh()
    }

    fun selectCurrency(currency: CurrencyCode) {
        if (_state.value.selectedCurrency == currency) return
        _state.update { it.copy(selectedCurrency = currency) }
        refresh()
    }

    fun previousMonth() {
        val prev = _state.value.selectedMonth.minus(DatePeriod(months = 1))
        _state.update { it.copy(selectedMonth = LocalDate(prev.year, prev.month, 1)) }
        refresh()
    }

    fun nextMonth() {
        val next = _state.value.selectedMonth.plus(DatePeriod(months = 1))
        _state.update { it.copy(selectedMonth = LocalDate(next.year, next.month, 1)) }
        refresh()
    }

    fun selectHeatmapDay(cell: HeatmapDayCell) {
        _state.update { it.copy(selectedHeatmapDay = cell) }
    }

    private fun buildSlices(
        entries: List<CategoryBreakdownEntry>,
        total: Money,
        allCategories: List<Category>,
        periodEntries: List<LedgerEntry>,
        reportingCurrency: CurrencyCode,
    ): List<ReportCategorySlice> {
        if (entries.isEmpty() || total.amount <= BigDecimal.ZERO) return emptyList()
        val childrenByParent = allCategories.groupBy { it.parentId }

        fun collectSubtreeIds(rootId: String): Set<String> {
            val result = mutableSetOf(rootId)
            val queue = ArrayDeque<String>()
            queue.add(rootId)
            while (queue.isNotEmpty()) {
                val id = queue.removeFirst()
                childrenByParent[id].orEmpty().forEach { child ->
                    if (result.add(child.id)) queue.add(child.id)
                }
            }
            return result
        }

        return entries
            .filter { it.amount.amount > BigDecimal.ZERO }
            .sortedByDescending { it.amount.amount }
            .map { entry ->
                val ratio = entry.amount.amount.divide(total.amount, RATIO_MODE)
                val percent = ratio.multiply(HUNDRED, RATIO_MODE)
                    .toStringExpanded()
                    .substringBefore('.')
                    .toIntOrNull()
                    ?.coerceIn(0, 100)
                    ?: 0
                val sweep = ratio.toStringExpanded().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0f

                val subRows = entry.children
                    .filter { it.amount.amount > BigDecimal.ZERO }
                    .sortedByDescending { it.amount.amount }
                    .map { child ->
                        val childPct = if (entry.amount.amount > BigDecimal.ZERO) {
                            child.amount.amount.multiply(HUNDRED, RATIO_MODE)
                                .divide(entry.amount.amount, RATIO_MODE)
                                .toStringExpanded()
                                .substringBefore('.')
                                .toIntOrNull()
                                ?.coerceIn(0, 100)
                                ?: 0
                        } else {
                            0
                        }
                        ReportSubcategoryRow(
                            categoryId = child.categoryId,
                            categoryName = child.categoryName.ifBlank { "Subcategoría" },
                            amount = child.amount,
                            shareOfParentPercent = childPct,
                        )
                    }

                val subtreeIds = collectSubtreeIds(entry.categoryId)
                val matchingTx = periodEntries
                    .sortedByDescending { it.occurredAt }
                    .mapNotNull { tx ->
                        val matchedAmt = when {
                            tx.categoryAllocations.isNotEmpty() -> {
                                val sum = tx.categoryAllocations
                                    .filter { it.categoryId in subtreeIds }
                                    .fold(BigDecimal.ZERO) { acc, a -> acc + a.amount.amount }
                                sum.takeIf { it > BigDecimal.ZERO }
                            }
                            tx.categoryId in subtreeIds -> tx.postings.single().amount.abs()
                            else -> null
                        } ?: return@mapNotNull null

                        ReportCategoryTransaction(
                            entryId = tx.id,
                            title = tx.note?.takeIf { it.isNotBlank() }
                                ?: tx.payee?.takeIf { it.isNotBlank() }
                                ?: entry.categoryName,
                            date = tx.occurredAt.toLocalDateTime(TimeZone.currentSystemDefault()).date,
                            amount = Money(matchedAmt, reportingCurrency),
                        )
                    }

                ReportCategorySlice(
                    categoryId = entry.categoryId,
                    categoryName = entry.categoryName.ifBlank { "Sin categoría" },
                    amount = entry.amount,
                    sharePercent = percent,
                    sweepFraction = sweep,
                    children = subRows,
                    transactions = matchingTx,
                )
            }
    }
}
