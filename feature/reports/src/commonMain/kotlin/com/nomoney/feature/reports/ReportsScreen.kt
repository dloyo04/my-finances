package com.nomoney.feature.reports

import com.nomoney.ui.chip.PixelCurrencyChoice
import com.nomoney.ui.format.formatMonthTitle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.ChartBar
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.ui.card.GroupedCard
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

/** Internal padding calibrated for Nothing report surfaces. */
private val cardInternalPadding: Dp = 20.dp
private val headerButtonSize: Dp = 40.dp
private val donutCanvasSize: Dp = 236.dp
private val donutStrokeWidth: Dp = 18.dp
private val donutInnerSafeWidth: Dp = 164.dp
private val heatmapDotSize: Dp = 30.dp

@Composable
fun ReportsRoute(
    onBack: () -> Unit = {},
    viewModel: ReportsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportsScreen(
        state = state,
        onBack = onBack,
        onSelectKind = viewModel::selectKind,
        onSelectDebtFilter = viewModel::selectDebtFilter,
        onSelectCurrency = viewModel::selectCurrency,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectHeatmapDay = viewModel::selectHeatmapDay,
    )
}

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onBack: () -> Unit,
    onSelectKind: (ReportKind) -> Unit,
    onSelectDebtFilter: (DebtFilter) -> Unit = {},
    onSelectCurrency: (CurrencyCode) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectHeatmapDay: (HeatmapDayCell) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var drilldownSlice by remember { mutableStateOf<ReportCategorySlice?>(null) }
    var focusedCategoryId by remember(state.selectedMonth, state.selectedKind, state.selectedCurrency) {
        mutableStateOf<String?>(null)
    }
    val focusedSlice = remember(state.slices, focusedCategoryId) {
        state.slices.firstOrNull { it.categoryId == focusedCategoryId } ?: state.slices.firstOrNull()
    }

    val activeTotal = when (state.selectedKind) {
        ReportKind.EXPENSES -> state.totalExpenses
        ReportKind.INCOME -> state.totalIncome
    }

    val slicePalette = listOf(
        if (state.selectedKind == ReportKind.EXPENSES) colors.primary else semantic.income.fg,
        colors.onSurface,
        colors.onSurfaceVariant,
        colors.surface3,
        colors.outline,
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.xl,
                end = spacing.xl,
                top = spacing.lg,
                bottom = dockClearance + spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(headerButtonSize)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretLeft,
                            contentDescription = "Volver",
                            tint = colors.onSurface,
                            size = 18.dp,
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                            BasicText(
                                text = "REPORTES",
                                style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                            )
                        }
                        if (state.activeProfileLabel != null) {
                            BasicText(
                                text = "PERFIL · ${state.activeProfileLabel.uppercase()}",
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                        }
                    }
                }
            }

            val forecast = state.forecast
            if (forecast != null) {
                item(key = "forecast") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .background(colors.surface.copy(alpha = 0.40f))
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = "PROYECCIÓN DE SALDO",
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                            val availFmt = MoneyDisplayFormatter.format(forecast.availableToday)
                            BasicText(
                                text = "DISPONIBLE: ${availFmt.symbol} ${availFmt.amount}",
                                style = typography.monoLabel.copy(color = colors.primary),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            listOf(7, 15, 30).forEach { days ->
                                val projected = forecast.balances[days]
                                if (projected != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                        BasicText(
                                            text = "${days}D",
                                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                        )
                                        val projFmt = MoneyDisplayFormatter.format(projected)
                                        BasicText(
                                            text = "${projFmt.symbol} ${projFmt.amount}",
                                            style = typography.bodyStrong.copy(color = colors.onSurface),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "controls") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    // Month selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.pill)
                            .background(colors.surface.copy(alpha = 0.40f))
                            .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPreviousMonth),
                            contentAlignment = Alignment.Center,
                        ) {
                            NoMoneyIcon(
                                icon = PhosphorIcons.Regular.CaretLeft,
                                contentDescription = "Mes anterior",
                                tint = colors.onSurface,
                                size = 16.dp,
                            )
                        }
                        BasicText(
                            text = formatMonthTitle(state.selectedMonth),
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onNextMonth),
                            contentAlignment = Alignment.Center,
                        ) {
                            NoMoneyIcon(
                                icon = PhosphorIcons.Regular.CaretRight,
                                contentDescription = "Mes siguiente",
                                tint = colors.onSurface,
                                size = 16.dp,
                            )
                        }
                    }

                    // Borderless Kind toggle + currency selector (matches widgets & Home)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(
                                ReportKind.EXPENSES to "GASTOS",
                                ReportKind.INCOME to "INGRESOS",
                            ).forEach { (kindOpt, label) ->
                                val selected = state.selectedKind == kindOpt
                                Column(
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectKind(kindOpt) },
                                    ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    BasicText(
                                        text = label,
                                        style = typography.monoLabel.copy(
                                            fontSize = 10.sp,
                                            color = if (selected) colors.onSurface else colors.onSurface3,
                                        ),
                                    )
                                    if (selected) {
                                        Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                                    } else {
                                        Spacer(modifier = Modifier.size(4.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            state.availableCurrencies.forEach { curr ->
                                PixelCurrencyChoice(
                                    label = curr.value,
                                    selected = curr == state.selectedCurrency,
                                    onClick = { onSelectCurrency(curr) },
                                )
                            }
                        }
                    }

                    // Borderless Debt filter strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            DebtFilter.ALL to "TODOS",
                            DebtFilter.EXCLUDE_DEBT to "SIN DEUDAS",
                            DebtFilter.ONLY_DEBT to "SOLO DEUDAS",
                        ).forEach { (filter, label) ->
                            val selected = state.debtFilter == filter
                            Column(
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectDebtFilter(filter) },
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                BasicText(
                                    text = label,
                                    style = typography.monoLabel.copy(
                                        fontSize = 9.5.sp,
                                        color = if (selected) colors.onSurface else colors.onSurface3,
                                    ),
                                )
                                if (selected) {
                                    Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                                } else {
                                    Spacer(modifier = Modifier.size(4.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Unified 3-column Nothing instrument flow summary separated by vertical dotted hairlines
            item(key = "flow-summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(shapes.card)
                        .background(colors.surface.copy(alpha = 0.40f))
                        .padding(horizontal = spacing.md, vertical = spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlowSummaryColumn(
                        label = "INGRESOS",
                        value = formatMoney(state.totalIncome, forceSign = MoneySign.POSITIVE),
                        valueColor = semantic.income.fg,
                        modifier = Modifier.weight(1f),
                    )
                    NothingDottedVerticalDivider(modifier = Modifier.fillMaxHeight())
                    FlowSummaryColumn(
                        label = "GASTOS",
                        value = formatMoney(state.totalExpenses, forceSign = MoneySign.NEGATIVE),
                        valueColor = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    NothingDottedVerticalDivider(modifier = Modifier.fillMaxHeight())
                    FlowSummaryColumn(
                        label = "NETO",
                        value = formatMoney(
                            state.netFlow,
                            forceSign = if (state.netFlow.amount < BigDecimal.ZERO) MoneySign.NEGATIVE else MoneySign.NONE,
                        ),
                        valueColor = if (state.netFlow.amount < BigDecimal.ZERO) semantic.expense.fg else colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "donut") {
                GroupedCard(
                    contentPadding = PaddingValues(cardInternalPadding),
                ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = if (state.selectedKind == ReportKind.EXPENSES) {
                                "DISTRIBUCIÓN DE GASTOS"
                            } else {
                                "DISTRIBUCIÓN DE INGRESOS"
                            },
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                        state.monthDeltaPercent?.let { delta ->
                            val isGood = if (state.selectedKind == ReportKind.EXPENSES) delta <= 0 else delta >= 0
                            val sign = if (delta > 0) "+" else ""
                            Box(
                                modifier = Modifier
                                    .clip(shapes.pill)
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = spacing.sm, vertical = 4.dp),
                            ) {
                                BasicText(
                                    text = "$sign$delta% VS MES ANT.",
                                    style = typography.monoLabel.copy(
                                        color = if (isGood) semantic.income.fg else semantic.expense.fg,
                                    ),
                                )
                            }
                        }
                    }

                    // Interactive Top Categories Ring + Focused Category Focal Panel (Rial-inspired in Nothing OS)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                    ) {
                        Box(
                            modifier = Modifier.size(136.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val trackColor = colors.surfaceVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val baseStrokePx = 16.dp.toPx()
                                val focusStrokePx = 21.dp.toPx()
                                val arcSize = Size(size.width - focusStrokePx, size.height - focusStrokePx)
                                val topLeft = Offset(focusStrokePx / 2f, focusStrokePx / 2f)

                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = baseStrokePx, cap = StrokeCap.Butt),
                                )

                                var startAngle = -90f
                                state.slices.forEachIndexed { idx, slice ->
                                    val sweep = (slice.sweepFraction * 360f).coerceAtLeast(2f)
                                    val gap = if (state.slices.size > 1) 3.5f else 0f
                                    val isFocused = focusedSlice?.categoryId == slice.categoryId
                                    val arcColor = slicePalette[idx % slicePalette.size]
                                        .copy(alpha = if (focusedSlice == null || isFocused) 1f else 0.40f)
                                    drawArc(
                                        color = arcColor,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - gap).coerceAtLeast(1.5f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(
                                            width = if (isFocused) focusStrokePx else baseStrokePx,
                                            cap = StrokeCap.Butt,
                                        ),
                                    )
                                    startAngle += sweep
                                }
                            }
                            BasicText(
                                text = focusedSlice?.let { "${it.sharePercent}%" } ?: "0%",
                                style = typography.title.copy(color = colors.onSurface),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            if (focusedSlice != null) {
                                val focusIdx = state.slices.indexOfFirst { it.categoryId == focusedSlice.categoryId }.coerceAtLeast(0)
                                val focusColor = slicePalette[focusIdx % slicePalette.size]
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                ) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(focusColor))
                                    BasicText(
                                        text = focusedSlice.categoryName.uppercase(),
                                        style = typography.monoLabel.copy(color = colors.onSurface),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicText(
                                    text = formatMoney(focusedSlice.amount),
                                    style = typography.display.copy(
                                        fontSize = 24.sp,
                                        color = if (state.selectedKind == ReportKind.INCOME) semantic.income.fg else colors.onSurface,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = "${focusedSlice.sharePercent}% DEL TOTAL · ${formatMoney(activeTotal)}",
                                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                                    maxLines = 2,
                                )
                            } else {
                                BasicText(
                                    text = if (state.selectedKind == ReportKind.EXPENSES) "TOTAL GASTOS" else "TOTAL INGRESOS",
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                                BasicText(
                                    text = formatMoney(activeTotal),
                                    style = typography.display.copy(fontSize = 24.sp, color = colors.onSurface),
                                )
                            }
                        }
                    }
                    }
                }
            }

            // Cashio-inspired Dot-Matrix Calendar Spending Heatmap
            if (state.heatmapDays.isNotEmpty()) {
                item(key = "heatmap") {
                    SpendingHeatmapCard(
                        days = state.heatmapDays,
                        leadingEmptyDays = state.leadingEmptyDays,
                        selectedDay = state.selectedHeatmapDay,
                        kind = state.selectedKind,
                        onSelectDay = onSelectHeatmapDay,
                    )
                }
            }

            item(key = "ranking-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "RANKING POR CATEGORÍA",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    if (state.slices.isNotEmpty()) {
                        BasicText(
                            text = "TOCA PARA DETALLE",
                            style = typography.monoLabel.copy(color = colors.onSurface3),
                        )
                    }
                }
            }

            if (state.slices.isEmpty() && !state.isLoading) {
                item(key = "empty-slices") {
                    GroupedCard(
                        contentPadding = PaddingValues(cardInternalPadding),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            NoMoneyIcon(
                                icon = PhosphorIcons.Regular.ChartBar,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                size = 32.dp,
                            )
                            BasicText(
                                text = "Sin movimientos en ${state.selectedCurrency.value}",
                                style = typography.title.copy(color = colors.onSurface),
                            )
                            BasicText(
                                text = "Prueba cambiando el mes, el filtro de deuda o la moneda para revisar tu distribución.",
                                style = typography.body.copy(color = colors.onSurfaceVariant),
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = state.slices,
                    key = { _, slice -> slice.categoryId },
                ) { index, slice ->
                    val accentColor = slicePalette[index % slicePalette.size]
                    CategoryRankingCard(
                        rank = index + 1,
                        slice = slice,
                        accentColor = accentColor,
                        onClick = {
                            if (focusedSlice?.categoryId == slice.categoryId) {
                                drilldownSlice = slice
                            } else {
                                focusedCategoryId = slice.categoryId
                            }
                        },
                    )
                }
            }
        }

        // Ivy Wallet-style Category Drill-Down Sheet (subcategories + movements)
        val activeDrill = drilldownSlice
        NoMoneyBottomSheet(
            visible = activeDrill != null,
            onDismiss = { drilldownSlice = null },
        ) {
            if (activeDrill != null) {
                CategoryDrilldownSheetContent(
                    slice = activeDrill,
                    isIncome = state.selectedKind == ReportKind.INCOME,
                )
            }
        }
    }
}

@Composable
private fun CategoryDrilldownSheetContent(
    slice: ReportCategorySlice,
    isIncome: Boolean,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = slice.categoryName,
                style = typography.headline.copy(color = colors.onSurface),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(colors.surfaceVariant)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            ) {
                BasicText(
                    text = "${slice.sharePercent}% DEL MES",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
            }
        }

        BasicText(
            text = formatMoney(slice.amount),
            style = typography.display.copy(
                fontSize = 32.sp,
                color = if (isIncome) semantic.income.fg else colors.onSurface,
            ),
        )

        if (slice.children.isNotEmpty()) {
            BasicText(
                text = "SUBCATEGORÍAS",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surfaceVariant)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                slice.children.forEach { child ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "↳ ${child.categoryName} (${child.shareOfParentPercent}%)",
                            style = typography.body.copy(color = colors.onSurface),
                            modifier = Modifier.weight(1f),
                        )
                        BasicText(
                            text = formatMoney(child.amount),
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                        )
                    }
                }
            }
        }

        BasicText(
            text = "MOVIMIENTOS (${slice.transactions.size})",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )

        if (slice.transactions.isEmpty()) {
            BasicText(
                text = "Sin movimientos directos registrados.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                slice.transactions.take(15).forEach { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.formCard)
                            .background(colors.surfaceVariant)
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                text = tx.title,
                                style = typography.bodyStrong.copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = tx.date.toString(),
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                        }
                        BasicText(
                            text = formatMoney(tx.amount),
                            style = typography.bodyStrong.copy(
                                color = if (isIncome) semantic.income.fg else colors.onSurface,
                            ),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun FlowSummaryColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = modifier.padding(horizontal = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BasicText(
            text = label,
            style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurfaceVariant),
            maxLines = 1,
        )
        BasicText(
            text = value,
            style = typography.bodyStrong.copy(fontSize = 12.5.sp, color = valueColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpendingHeatmapCard(
    days: List<HeatmapDayCell>,
    leadingEmptyDays: Int,
    selectedDay: HeatmapDayCell?,
    kind: ReportKind,
    onSelectDay: (HeatmapDayCell) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    val weekHeaders = listOf("L", "M", "X", "J", "V", "S", "D")
    val paddedCells: List<HeatmapDayCell?> = List(leadingEmptyDays) { null } + days
    val rows = paddedCells.chunked(7)

    // Progressive Signal Red (expenses) or Income Green (income) heat scale — instantly readable by spend weight
    val heatBase = if (kind == ReportKind.EXPENSES) colors.primary else semantic.income.fg
    val heatLevels = listOf(
        colors.surfaceVariant,
        heatBase.copy(alpha = 0.22f),
        heatBase.copy(alpha = 0.48f),
        heatBase.copy(alpha = 0.74f),
        heatBase,
    )

    GroupedCard(
        contentPadding = PaddingValues(cardInternalPadding),
    ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = if (kind == ReportKind.EXPENSES) "GASTO POR DÍA" else "INGRESOS POR DÍA",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            BasicText(
                text = "INTENSIDAD",
                style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurface3),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            weekHeaders.forEach { header ->
                Box(
                    modifier = Modifier.size(heatmapDotSize),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = header,
                        style = typography.monoLabel.copy(
                            fontSize = 9.5.sp,
                            color = colors.onSurface3,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (col in 0 until 7) {
                        val cell = week.getOrNull(col)
                        if (cell == null) {
                            Spacer(modifier = Modifier.size(heatmapDotSize))
                        } else {
                            val isSelected = selectedDay?.date == cell.date
                            val level = cell.intensityLevel.coerceIn(0, 4)
                            val bg = heatLevels[level]
                            val fg = when {
                                level >= 3 -> onColorFor(heatBase)
                                level >= 1 -> colors.onSurface
                                else -> colors.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .size(heatmapDotSize)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.5.dp, colors.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectDay(cell) },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = cell.dayOfMonth.toString(),
                                    style = typography.caption.copy(
                                        fontSize = 11.sp,
                                        color = fg,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        NothingDottedHorizontalDivider()

        // Selected day readout + 5-step Signal Red / Income Green legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedDay != null) {
                val metric = if (kind == ReportKind.EXPENSES) selectedDay.spent else selectedDay.income
                BasicText(
                    text = "DÍA ${selectedDay.dayOfMonth} · ${formatMoney(metric)}",
                    style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurface),
                )
            } else {
                BasicText(
                    text = "TOCA UN DÍA",
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "MENOR", style = typography.monoLabel.copy(fontSize = 8.5.sp, color = colors.onSurface3))
                Spacer(modifier = Modifier.size(5.dp))
                heatLevels.forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
                Spacer(modifier = Modifier.size(5.dp))
                BasicText(text = "MAYOR", style = typography.monoLabel.copy(fontSize = 8.5.sp, color = colors.onSurface3))
            }
        }
    }
    }
}

@Composable
private fun CategoryRankingCard(
    rank: Int,
    slice: ReportCategorySlice,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    GroupedCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(horizontal = cardInternalPadding, vertical = spacing.md),
    ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = "$rank. ${slice.categoryName}",
                        style = typography.bodyStrong.copy(color = colors.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (slice.transactions.isNotEmpty()) {
                        BasicText(
                            text = "${slice.transactions.size} movs · ${slice.sharePercent}%",
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BasicText(
                    text = formatMoney(slice.amount),
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretRight,
                    contentDescription = "Ver detalle",
                    tint = colors.onSurface3,
                    size = 14.dp,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(shapes.pill)
                .background(colors.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(slice.sweepFraction.coerceIn(0.04f, 1f))
                    .height(6.dp)
                    .clip(shapes.pill)
                    .background(accentColor),
            )
        }
    }
    }
}

private fun formatMoney(money: Money, forceSign: MoneySign? = null): String {
    val formatted = MoneyDisplayFormatter.format(money)
    val effectiveSign = forceSign ?: formatted.sign
    val prefix = when (effectiveSign) {
        MoneySign.NEGATIVE -> "−"
        MoneySign.POSITIVE -> "+"
        MoneySign.NONE -> ""
    }
    return "$prefix${formatted.symbol} ${formatted.amount}"
}
