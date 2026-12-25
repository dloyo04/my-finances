package com.nomoney.feature.budgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Wallet
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.domain.BudgetMonthRow
import com.nomoney.budgets.domain.BudgetStatus
import com.nomoney.budgets.domain.UnbudgetedCategory
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NothingFullScreenForm
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

/** Internal padding for Nothing budget cards, calibrated to match Dashboard and Accounts cards. */
private val cardInternalPadding: Dp = 20.dp
private val headerButtonSize: Dp = 40.dp
private val badgeCircleSize: Dp = 38.dp
private val heroAmountSize = 38.sp
private val cardRemainingAmountSize = 24.sp
private val paceBarHeight: Dp = 14.dp

@Composable
fun BudgetsRoute(
    onBack: () -> Unit = {},
    viewModel: BudgetsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current
    androidx.compose.runtime.LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { feedback.error(it) }
    }
    BudgetsScreen(
        state = state,
        onBack = onBack,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onCreateBudget = { categoryId, rawLimit, onSuccess ->
            viewModel.create(categoryId, rawLimit) {
                feedback.success("Presupuesto creado")
                onSuccess()
            }
        },
        onEditBudget = { budgetId, rawLimit, onSuccess ->
            viewModel.edit(budgetId, rawLimit) {
                feedback.success("Presupuesto actualizado")
                onSuccess()
            }
        },
        onDeleteBudget = { budgetId, onSuccess ->
            viewModel.delete(budgetId) {
                feedback.delete("Presupuesto eliminado")
                onSuccess()
            }
        },
        onClearMessage = viewModel::clearMessage,
    )
}

@Composable
fun BudgetsScreen(
    state: BudgetsUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCreateBudget: (categoryId: String, rawLimit: String, onSuccess: () -> Unit) -> Unit,
    onEditBudget: (budgetId: String, rawLimit: String, onSuccess: () -> Unit) -> Unit,
    onDeleteBudget: (budgetId: String, onSuccess: () -> Unit) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingRow by remember { mutableStateOf<BudgetMonthRow?>(null) }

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(headerButtonSize)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant.copy(alpha = 0.40f))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                            BasicText(
                                text = "PRESUPUESTOS",
                                style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                            )
                        }
                    }

                    HeaderCreatePill(
                        label = "Crear",
                        onClick = {
                            onClearMessage()
                            showCreateSheet = true
                        },
                    )
                }
            }

            item(key = "month-switcher") {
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
            }

            // Borderless Hero + Cashew-inspired Safe Daily Spend & Pace Bar
            item(key = "hero-ready-to-assign") {
                val isNegative = state.readyToAssign.amount < BigDecimal.ZERO
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText(
                            text = "DISPONIBLE POR PRESUPUESTAR",
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                        BasicText(
                            text = formatMoneyCompact(state.readyToAssign, includeSign = isNegative),
                            style = typography.display.copy(
                                fontSize = heroAmountSize,
                                color = if (isNegative) semantic.expense.fg else colors.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (state.excludesOtherCurrencies) {
                        BasicText(
                            text = "Totales parciales en ${state.baseCurrency.value}: no incluyen otras monedas.",
                            style = typography.caption.copy(color = colors.onSurfaceVariant),
                        )
                    }

                    // Overall budget health & Cashew daily allowance card
                    if (state.rows.isNotEmpty()) {
                        val overallFill = (state.overallPercentSpent / 100f).coerceIn(0f, 1f)
                        val overOverall = state.totalRemaining.amount < BigDecimal.ZERO
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.card)
                                .background(colors.surface.copy(alpha = 0.40f))
                                .padding(cardInternalPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "RITMO DEL MES",
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                                BasicText(
                                    text = "${state.overallPercentSpent}% CONSUMIDO",
                                    style = typography.monoLabel.copy(
                                        color = if (overOverall) semantic.expense.fg else colors.onSurface,
                                    ),
                                )
                            }

                            PaceProgressBar(
                                fillFraction = overallFill,
                                paceMarkerFraction = state.monthElapsedFraction,
                                barColor = if (overOverall) semantic.expense.fg else colors.onSurface,
                            )

                            state.safeDailySpend?.let { daily ->
                                BasicText(
                                    text = if (overOverall) {
                                        "Presupuesto mensual excedido por ${formatMoneyCompact(state.totalRemaining.copy(amount = state.totalRemaining.amount.abs()))}"
                                    } else {
                                        "Margen diario: ${formatMoneyCompact(daily)} / día (${state.daysRemainingInMonth}d restantes)"
                                    },
                                    style = typography.caption.copy(
                                        color = if (overOverall) semantic.expense.fg else colors.onSurfaceVariant,
                                    ),
                                )
                            }

                            // Ivy-style 2-column footer summary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.formCard)
                                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(
                                        text = "GASTADO",
                                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                    )
                                    BasicText(
                                        text = formatMoneyCompact(state.totalSpent),
                                        style = typography.bodyStrong.copy(color = colors.onSurface),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(colors.surface3),
                                )
                                Column(
                                    modifier = Modifier.weight(1f).padding(start = spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    BasicText(
                                        text = "ASIGNADO",
                                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                    )
                                    BasicText(
                                        text = formatMoneyCompact(state.totalAssigned),
                                        style = typography.bodyStrong.copy(color = colors.onSurface),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.errorMessage != null) {
                item(key = "error") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .background(colors.surfaceVariant.copy(alpha = 0.40f))
                            .padding(spacing.md),
                    ) {
                        BasicText(
                            text = state.errorMessage,
                            style = typography.body.copy(color = semantic.expense.fg),
                        )
                    }
                }
            }

            if (state.rows.isEmpty() && !state.isLoading) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .background(colors.surface.copy(alpha = 0.40f))
                            .padding(cardInternalPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.Wallet,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            size = 36.dp,
                        )
                        BasicText(
                            text = "Sin presupuestos en este mes",
                            style = typography.title.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = "Asigna un límite mensual por categoría para ver tu margen diario y tu ritmo de gasto.",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                        FilledButton(
                            label = "Crear presupuesto",
                            onClick = {
                                onClearMessage()
                                showCreateSheet = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                item(key = "section-categories") {
                    BasicText(
                        text = "CATEGORÍAS PRESUPUESTADAS (${state.rows.size})",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                }
                items(items = state.rows, key = { it.budgetId }) { row ->
                    BudgetRowCard(
                        row = row,
                        monthElapsedFraction = state.monthElapsedFraction,
                        onClick = {
                            onClearMessage()
                            editingRow = row
                        },
                    )
                }
            }
        }

        // Create Budget Full-Screen Nothing OS Form
        NothingFullScreenForm(
            visible = showCreateSheet,
            title = "NUEVO PRESUPUESTO",
            onDismiss = { showCreateSheet = false },
        ) {
            CreateBudgetSheetContent(
                categories = state.unbudgetedCategories,
                currencyCode = state.baseCurrency.value,
                errorMessage = state.errorMessage,
                onSave = { categoryId, limit ->
                    onCreateBudget(categoryId, limit) { showCreateSheet = false }
                },
                onCancel = { showCreateSheet = false },
            )
        }

        // Edit / Delete Budget Full-Screen Nothing OS Form
        val currentEdit = editingRow
        NothingFullScreenForm(
            visible = currentEdit != null,
            title = currentEdit?.categoryName?.ifBlank { "PRESUPUESTO" } ?: "PRESUPUESTO",
            onDismiss = { editingRow = null },
        ) {
            if (currentEdit != null) {
                EditBudgetSheetContent(
                    row = currentEdit,
                    errorMessage = state.errorMessage,
                    onSave = { newLimit ->
                        onEditBudget(currentEdit.budgetId, newLimit) { editingRow = null }
                    },
                    onDelete = {
                        onDeleteBudget(currentEdit.budgetId) { editingRow = null }
                    },
                )
            }
        }
    }
}

/**
 * Cashew-inspired spending bar with a vertical "today" pace marker rendered in Nothing monochrome + red.
 */
@Composable
private fun PaceProgressBar(
    fillFraction: Float,
    paceMarkerFraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = NoMoneyTheme.colors.surfaceVariant
    val markerColor = NoMoneyTheme.colors.primary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(paceBarHeight),
    ) {
        val barH = size.height * 0.52f
        val barTop = (size.height - barH) / 2f
        val radius = CornerRadius(barH / 2f, barH / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barH),
            cornerRadius = radius,
        )

        val clampedFill = fillFraction.coerceIn(0f, 1f)
        if (clampedFill > 0f) {
            drawRoundRect(
                color = barColor,
                topLeft = Offset(0f, barTop),
                size = Size((size.width * clampedFill).coerceAtLeast(barH), barH),
                cornerRadius = radius,
            )
        }

        if (paceMarkerFraction > 0.02f && paceMarkerFraction < 0.98f) {
            val markerX = size.width * paceMarkerFraction
            drawRoundRect(
                color = markerColor,
                topLeft = Offset(markerX - 1.5.dp.toPx(), 0f),
                size = Size(3.dp.toPx(), size.height),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun BudgetRowCard(
    row: BudgetMonthRow,
    monthElapsedFraction: Float,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    val percentInt = row.percentSpent.toStringExpanded().substringBefore('.').toIntOrNull() ?: 0
    val fillFraction = (percentInt / 100f).coerceIn(0f, 1f)
    val barColor = when (row.status) {
        BudgetStatus.Over -> semantic.expense.fg
        BudgetStatus.Warn -> colors.primary
        BudgetStatus.Ok -> colors.onSurface
    }
    val statusText = when (row.status) {
        BudgetStatus.Over -> "EXCEDIDO"
        BudgetStatus.Warn -> "CERCA · $percentInt%"
        BudgetStatus.Ok -> "$percentInt%"
    }
    val remaining = if (row.assigned.currency == row.spent.currency) {
        row.assigned - row.spent
    } else {
        row.assigned
    }
    val isOver = remaining.amount < BigDecimal.ZERO
    val initials = row.categoryName.trim().take(2).uppercase().ifEmpty { "CT" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(colors.surface.copy(alpha = 0.40f))
            .clickable(onClick = onClick)
            .padding(cardInternalPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(badgeCircleSize)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f)),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = initials,
                    style = typography.monoLabel.copy(color = colors.onSurface),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = row.categoryName.ifBlank { "Categoría" },
                    style = typography.title.copy(color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = (if (isOver) "EXCESO DEL MES" else "DISPONIBLE ESTE MES") + " · ${row.assigned.currency.value}",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
            }
            Box(
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(if (row.status == BudgetStatus.Over) semantic.expense.fg else colors.surfaceVariant)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            ) {
                BasicText(
                    text = statusText,
                    style = typography.monoLabel.copy(
                        color = if (row.status == BudgetStatus.Over) onColorFor(semantic.expense.fg) else colors.onSurfaceVariant,
                    ),
                )
            }
        }

        // Prominent remaining amount in Nothing Dots
        BasicText(
            text = formatMoneyCompact(remaining, includeSign = isOver),
            style = typography.display.copy(
                fontSize = cardRemainingAmountSize,
                color = if (isOver) semantic.expense.fg else colors.onSurface,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Pace progress bar with today tick
        PaceProgressBar(
            fillFraction = fillFraction,
            paceMarkerFraction = monthElapsedFraction,
            barColor = barColor,
        )

        // Ivy-style 2-column footer: Spent | Limit
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.formCard)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = "GASTADO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(text = formatMoneyCompact(row.spent), style = typography.bodyStrong.copy(color = colors.onSurface))
            }
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(colors.surface3))
            Column(modifier = Modifier.weight(1f).padding(start = spacing.md)) {
                BasicText(text = "LÍMITE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(text = formatMoneyCompact(row.assigned), style = typography.bodyStrong.copy(color = colors.onSurface))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateBudgetSheetContent(
    categories: List<UnbudgetedCategory>,
    currencyCode: String,
    errorMessage: String?,
    onSave: (categoryId: String, rawLimit: String) -> Unit,
    onCancel: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var selectedId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }
    var limitInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        if (categories.isEmpty()) {
            BasicText(
                text = "Todas tus categorías de gasto ya tienen un presupuesto asignado en este mes.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
            TonalButton(label = "Cerrar", onClick = onCancel, modifier = Modifier.fillMaxWidth())
        } else {
            BasicText(
                text = "CATEGORÍA",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                categories.forEach { cat ->
                    val isSelected = cat.id == selectedId
                    Box(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(if (isSelected) colors.primary else colors.surfaceVariant)
                            .clickable { selectedId = cat.id }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = cat.name,
                            style = typography.label.copy(
                                color = if (isSelected) onColorFor(colors.primary) else colors.onSurface,
                            ),
                        )
                    }
                }
            }

            BasicText(
                text = "LÍMITE MENSUAL ($currencyCode)",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
            ) {
                if (limitInput.isEmpty()) {
                    BasicText(
                        text = "0.00",
                        style = typography.title.copy(color = colors.onSurfaceVariant),
                    )
                }
                BasicTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = typography.title.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Quick amount presets
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                listOf("50", "100", "200", "500").forEach { preset ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shapes.pill)
                            .background(colors.surfaceVariant.copy(alpha = 0.70f))
                            .clickable { limitInput = preset }
                            .padding(vertical = spacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(text = preset, style = typography.monoLabel.copy(color = colors.onSurface))
                    }
                }
            }

            if (errorMessage != null) {
                BasicText(
                    text = errorMessage,
                    style = typography.caption.copy(color = semantic.expense.fg),
                )
            }

            FilledButton(
                label = "Guardar presupuesto",
                onClick = {
                    val catId = selectedId ?: return@FilledButton
                    onSave(catId, limitInput)
                },
                enabled = selectedId != null && limitInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun EditBudgetSheetContent(
    row: BudgetMonthRow,
    errorMessage: String?,
    onSave: (rawLimit: String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var limitInput by remember(row.budgetId) { mutableStateOf(row.assigned.amount.toStringExpanded()) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        BasicText(
            text = "NUEVO LÍMITE MENSUAL (${row.assigned.currency.value})",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.lg, vertical = spacing.md),
        ) {
            BasicTextField(
                value = limitInput,
                onValueChange = { limitInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = typography.title.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Quick delta buttons (+25, +50, +100)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf(25, 50, 100).forEach { delta ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shapes.pill)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f))
                        .clickable {
                            val current = runCatching { BigDecimal.parseString(limitInput.replace(',', '.')) }
                                .getOrDefault(BigDecimal.ZERO)
                            limitInput = (current + BigDecimal.fromInt(delta)).toStringExpanded()
                        }
                        .padding(vertical = spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(text = "+$delta", style = typography.monoLabel.copy(color = colors.onSurface))
                }
            }
        }

        if (errorMessage != null) {
            BasicText(
                text = errorMessage,
                style = typography.caption.copy(color = semantic.expense.fg),
            )
        }

        FilledButton(
            label = "Actualizar límite",
            onClick = { onSave(limitInput) },
            enabled = limitInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.pill)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .clickable(onClick = onDelete)
                .padding(vertical = spacing.md),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoMoneyIcon(
                icon = PhosphorIcons.Regular.Trash,
                contentDescription = null,
                tint = semantic.expense.fg,
                size = 16.dp,
            )
            Spacer(modifier = Modifier.size(spacing.xs))
            BasicText(
                text = "Eliminar presupuesto",
                style = typography.label.copy(color = semantic.expense.fg),
            )
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

private fun formatMoneyCompact(money: Money, includeSign: Boolean = false): String {
    val formatted = MoneyDisplayFormatter.format(money)
    val prefix = when {
        includeSign && formatted.sign == MoneySign.NEGATIVE -> "−"
        includeSign && formatted.sign == MoneySign.POSITIVE -> "+"
        else -> ""
    }
    return "$prefix${formatted.symbol} ${formatted.amount}"
}

private fun formatMonthTitle(date: LocalDate): String {
    val monthNames = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    )
    val name = monthNames[(date.month.number - 1).coerceIn(0, 11)]
    return "$name ${date.year}"
}
