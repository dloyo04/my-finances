package com.nomoney.feature.recurring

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
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.Pause
import com.adamglin.phosphoricons.regular.Play
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Repeat
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.X
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.ledger.domain.Account
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.recurring.domain.EntryDirection
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NothingFullScreenForm
import org.koin.compose.viewmodel.koinViewModel

private val cardInternalPadding: Dp = 20.dp
private val headerButtonSize: Dp = 40.dp
private val heroBurnSize = 36.sp
private val cardAmountSize = 26.sp

@Composable
fun RecurringRoute(
    onBack: () -> Unit = {},
    onMutated: () -> Unit = {},
    viewModel: RecurringViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current
    androidx.compose.runtime.LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { feedback.error(it) }
    }
    RecurringScreen(
        state = state,
        onBack = onBack,
        onSelectFilter = viewModel::selectFilter,
        onProcessDueNow = {
            viewModel.processDueNow {
                feedback.success("Recurrentes procesados")
                onMutated()
            }
        },
        onCreate = { name, rawAmount, direction, accountId, categoryId, frequency, onSuccess ->
            viewModel.create(name, rawAmount, direction, accountId, categoryId, frequency) {
                feedback.success("Recurrente creado")
                onSuccess()
            }
        },
        onCreateInstallmentPlan = { provider, concept, rawTotal, rawInitial, count, frequency, accountId, categoryId, onSuccess ->
            viewModel.createInstallmentPlan(
                provider = provider,
                concept = concept,
                rawTotal = rawTotal,
                rawInitial = rawInitial,
                installmentCount = count,
                frequency = frequency,
                accountId = accountId,
                categoryId = categoryId,
            ) {
                feedback.success("Plan de $count cuotas creado")
                onMutated()
                onSuccess()
            }
        },
        onEdit = { templateId, name, rawAmount, currency, categoryId, frequency, onSuccess ->
            viewModel.edit(templateId, name, rawAmount, currency, categoryId, frequency) {
                feedback.success("Recurrente actualizado")
                onSuccess()
            }
        },
        onPause = { id ->
            viewModel.pause(id)
            feedback.success("Recurrente pausado")
        },
        onResume = { id ->
            viewModel.resume(id)
            feedback.success("Recurrente reanudado")
        },
        onCancel = { id ->
            viewModel.cancel(id)
            feedback.delete("Recurrente cancelado")
        },
        onClearMessage = viewModel::clearMessage,
    )
}

@Composable
fun RecurringScreen(
    state: RecurringUiState,
    onBack: () -> Unit,
    onSelectFilter: (RecurringFilter) -> Unit,
    onProcessDueNow: () -> Unit,
    onCreate: (
        name: String,
        rawAmount: String,
        direction: EntryDirection,
        accountId: String,
        categoryId: String?,
        frequency: RecurringFrequency,
        onSuccess: () -> Unit,
    ) -> Unit,
    onCreateInstallmentPlan: (
        provider: String,
        concept: String,
        rawTotal: String,
        rawInitial: String,
        installmentCount: Int,
        frequency: RecurringFrequency,
        accountId: String,
        categoryId: String?,
        onSuccess: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onEdit: (
        templateId: String,
        name: String,
        rawAmount: String,
        currency: CurrencyCode,
        categoryId: String?,
        frequency: RecurringFrequency,
        onSuccess: () -> Unit,
    ) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RecurringRowItem?>(null) }

    val filteredItems = remember(state.items, state.filter) {
        when (state.filter) {
            RecurringFilter.ACTIVE -> state.items.filter { it.status == RecurringTemplateStatus.ACTIVE }
            RecurringFilter.INSTALLMENTS -> state.items.filter {
                it.status == RecurringTemplateStatus.ACTIVE && it.endDate != null
            }
            RecurringFilter.PAUSED -> state.items.filter { it.status == RecurringTemplateStatus.PAUSED }
            RecurringFilter.HISTORY -> state.items.filter {
                it.status == RecurringTemplateStatus.COMPLETED || it.status == RecurringTemplateStatus.CANCELLED
            }
        }
    }
    val dueNowItems = remember(filteredItems, state.filter) {
        if (state.filter == RecurringFilter.ACTIVE || state.filter == RecurringFilter.INSTALLMENTS) {
            filteredItems.filter { it.isDueNow }
        } else {
            emptyList()
        }
    }
    val upcomingItems = remember(filteredItems, state.filter) {
        if (state.filter == RecurringFilter.ACTIVE || state.filter == RecurringFilter.INSTALLMENTS) {
            filteredItems.filterNot { it.isDueNow }
        } else {
            filteredItems
        }
    }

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
                                text = "RECURRENTES",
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

            // Borderless Monthly Commitment Hero
            item(key = "monthly-burn-hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    BasicText(
                        text = "GASTO FIJO MENSUAL ESTIMADO (${state.baseCurrency.value})",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = formatPlainMoney(state.monthlyExpenseBurn),
                        style = typography.display.copy(fontSize = heroBurnSize, color = colors.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = "Ingresos fijos estimados: +${formatPlainMoney(state.monthlyIncomeEstimate)} / mes",
                        style = typography.caption.copy(color = semantic.income.fg),
                    )
                }
            }

            if (state.statusMessage != null) {
                item(key = "status") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.card)
                            .background(colors.surface.copy(alpha = 0.40f))
                            .padding(spacing.md),
                    ) {
                        BasicText(
                            text = state.statusMessage,
                            style = typography.body.copy(color = colors.onSurface),
                        )
                    }
                }
            }

            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.pill)
                        .background(colors.surface.copy(alpha = 0.40f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RecurringFilter.entries.forEach { tab ->
                        val selected = tab == state.filter
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shapes.pill)
                                .background(if (selected) colors.primary else Color.Transparent)
                                .clickable { onSelectFilter(tab) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = tab.label,
                                style = typography.label.copy(
                                    color = if (selected) onColorFor(colors.primary) else colors.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }

            if (filteredItems.isEmpty() && !state.isLoading) {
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
                            icon = PhosphorIcons.Regular.Repeat,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            size = 36.dp,
                        )
                        BasicText(
                            text = "Sin plantillas en esta sección",
                            style = typography.title.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = "Programa suscripciones, alquileres o pagos fijos para registrarlos en un toque cuando correspondan.",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                        if (state.filter == RecurringFilter.ACTIVE) {
                            FilledButton(
                                label = "Nuevo recurrente",
                                onClick = {
                                    onClearMessage()
                                    showCreateSheet = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                // Ivy-style Section 1: Overdue / Due Today
                if (dueNowItems.isNotEmpty()) {
                    item(key = "due-banner") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.card)
                                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                                .padding(cardInternalPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.primary),
                                    )
                                    BasicText(
                                        text = "${dueNowItems.size} PENDIENTES HOY",
                                        style = typography.monoLabel.copy(color = colors.primary),
                                    )
                                }
                            }
                            FilledButton(
                                label = "Registrar pendientes ahora",
                                onClick = onProcessDueNow,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    items(items = dueNowItems, key = { "due-${it.id}" }) { row ->
                        RecurringTemplateCard(
                            item = row,
                            onEditClick = {
                                onClearMessage()
                                editingItem = row
                            },
                            onPause = { onPause(row.id) },
                            onResume = { onResume(row.id) },
                            onCancel = { onCancel(row.id) },
                        )
                    }
                }

                // Ivy-style Section 2: Upcoming (or Paused / History)
                if (upcomingItems.isNotEmpty()) {
                    if (state.filter == RecurringFilter.ACTIVE) {
                        item(key = "upcoming-header") {
                            BasicText(
                                text = "PRÓXIMOS (${upcomingItems.size})",
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                        }
                    }
                    items(items = upcomingItems, key = { it.id }) { row ->
                        RecurringTemplateCard(
                            item = row,
                            onEditClick = {
                                if (row.status == RecurringTemplateStatus.ACTIVE || row.status == RecurringTemplateStatus.PAUSED) {
                                    onClearMessage()
                                    editingItem = row
                                }
                            },
                            onPause = { onPause(row.id) },
                            onResume = { onResume(row.id) },
                            onCancel = { onCancel(row.id) },
                        )
                    }
                }
            }
        }

        NothingFullScreenForm(
            visible = showCreateSheet,
            title = "NUEVO RECURRENTE / CUOTAS",
            onDismiss = { showCreateSheet = false },
        ) {
            CreateRecurringSheetContent(
                accounts = state.activeAccounts,
                categories = state.activeCategories,
                errorMessage = state.errorMessage,
                onSave = { name, amount, direction, accountId, categoryId, frequency ->
                    onCreate(name, amount, direction, accountId, categoryId, frequency) {
                        showCreateSheet = false
                    }
                },
                onSaveInstallmentPlan = { provider, concept, rawTotal, rawInitial, count, frequency, accountId, categoryId ->
                    onCreateInstallmentPlan(
                        provider,
                        concept,
                        rawTotal,
                        rawInitial,
                        count,
                        frequency,
                        accountId,
                        categoryId,
                    ) {
                        showCreateSheet = false
                    }
                },
                onClose = { showCreateSheet = false },
            )
        }

        val currentEdit = editingItem
        NothingFullScreenForm(
            visible = currentEdit != null,
            title = "EDITAR RECURRENTE",
            onDismiss = { editingItem = null },
        ) {
            if (currentEdit != null) {
                EditRecurringSheetContent(
                    item = currentEdit,
                    categories = state.activeCategories,
                    errorMessage = state.errorMessage,
                    onSave = { name, amount, categoryId, frequency ->
                        onEdit(currentEdit.id, name, amount, currentEdit.amount.currency, categoryId, frequency) {
                            editingItem = null
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RecurringTemplateCard(
    item: RecurringRowItem,
    onEditClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    val isIncome = item.direction == EntryDirection.INCOME
    val amountText = formatSignedMoney(item.amount, isIncome)
    val dueKicker = when {
        item.isDueNow -> "VENCE HOY · ${item.nextDate}"
        item.daysUntilNext == 1 -> "PRÓXIMO · MAÑANA (${item.nextDate})"
        item.daysUntilNext > 1 -> "PRÓXIMO · EN ${item.daysUntilNext} DÍAS (${item.nextDate})"
        else -> "PROGRAMADO · ${item.nextDate}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(colors.surface.copy(alpha = 0.40f))
            .clickable(onClick = onEditClick)
            .padding(cardInternalPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        // Ivy Wallet screen_6 style top pill row: Category pill + Account pill + Frequency
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (!item.categoryName.isNullOrBlank()) {
                    MetaBadge(icon = PhosphorIcons.Regular.Tag, text = item.categoryName)
                }
                MetaBadge(icon = PhosphorIcons.Regular.Bank, text = item.accountName)
                if (!item.installmentBadge.isNullOrBlank()) {
                    MetaBadge(icon = PhosphorIcons.Regular.Repeat, text = item.installmentBadge)
                }
            }
            Box(
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(colors.surface3)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            ) {
                BasicText(
                    text = frequencyLabel(item.frequency).uppercase(),
                    style = typography.monoLabel.copy(color = colors.onSurface),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(
                text = dueKicker,
                style = typography.monoLabel.copy(
                    color = if (item.isDueNow) colors.primary else colors.onSurfaceVariant,
                ),
            )
            BasicText(
                text = item.name,
                style = typography.title.copy(color = colors.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        BasicText(
            text = amountText,
            style = typography.display.copy(
                fontSize = cardAmountSize,
                color = if (isIncome) semantic.income.fg else colors.onSurface,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (item.status == RecurringTemplateStatus.ACTIVE || item.status == RecurringTemplateStatus.PAUSED) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (item.status == RecurringTemplateStatus.ACTIVE) {
                    ActionPill(
                        label = "Pausar",
                        icon = PhosphorIcons.Regular.Pause,
                        tint = colors.onSurface,
                        onClick = onPause,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    ActionPill(
                        label = "Reanudar",
                        icon = PhosphorIcons.Regular.Play,
                        tint = colors.onSurface,
                        onClick = onResume,
                        modifier = Modifier.weight(1f),
                    )
                }
                ActionPill(
                    label = "Cancelar",
                    icon = PhosphorIcons.Regular.X,
                    tint = semantic.expense.fg,
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetaBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    val colors = NoMoneyTheme.colors
    val shapes = NoMoneyTheme.shapes
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = Modifier
            .clip(shapes.pill)
            .background(colors.surfaceVariant.copy(alpha = 0.40f))
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoMoneyIcon(icon = icon, contentDescription = null, tint = colors.onSurfaceVariant, size = 12.dp)
        BasicText(
            text = text,
            style = typography.caption.copy(color = colors.onSurface),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val shapes = NoMoneyTheme.shapes
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = modifier
            .clip(shapes.pill)
            .background(colors.surfaceVariant.copy(alpha = 0.40f))
            .clickable(onClick = onClick)
            .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoMoneyIcon(icon = icon, contentDescription = null, tint = tint, size = 14.dp)
        Spacer(modifier = Modifier.size(6.dp))
        BasicText(text = label, style = typography.label.copy(color = tint))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateRecurringSheetContent(
    accounts: List<Account>,
    categories: List<Category>,
    errorMessage: String?,
    onSave: (
        name: String,
        amount: String,
        direction: EntryDirection,
        accountId: String,
        categoryId: String?,
        frequency: RecurringFrequency,
    ) -> Unit,
    onSaveInstallmentPlan: (
        provider: String,
        concept: String,
        rawTotal: String,
        rawInitial: String,
        installmentCount: Int,
        frequency: RecurringFrequency,
        accountId: String,
        categoryId: String?,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onClose: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var isInstallmentMode by remember { mutableStateOf(false) }
    var bnplProvider by remember { mutableStateOf("Cashea") }
    var bnplConcept by remember { mutableStateOf("") }
    var bnplTotal by remember { mutableStateOf("") }
    var bnplInitial by remember { mutableStateOf("") }
    var bnplCount by remember { mutableStateOf(3) }
    var bnplFrequency by remember { mutableStateOf(RecurringFrequency.BIWEEKLY) }

    var direction by remember { mutableStateOf(EntryDirection.EXPENSE) }
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    val matchingCategories = remember(categories, direction, isInstallmentMode) {
        categories.filter { cat ->
            if (isInstallmentMode) {
                cat.kind == CategoryKind.EXPENSE || cat.kind == CategoryKind.BOTH
            } else {
                when (direction) {
                    EntryDirection.EXPENSE -> cat.kind == CategoryKind.EXPENSE || cat.kind == CategoryKind.BOTH
                    EntryDirection.INCOME -> cat.kind == CategoryKind.INCOME || cat.kind == CategoryKind.BOTH
                }
            }
        }
    }
    var selectedCategoryId by remember(matchingCategories) { mutableStateOf<String?>(null) }
    var selectedFrequency by remember { mutableStateOf(RecurringFrequency.MONTHLY) }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        if (accounts.isEmpty()) {
            BasicText(
                text = "Primero crea al menos una cuenta activa para programar pagos o ingresos recurrentes.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
            TonalButton(label = "Cerrar", onClick = onClose, modifier = Modifier.fillMaxWidth())
        } else {
            // Mode switcher: Standard Recurring vs BNPL / Installments (Cashea, Krece, Cards)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(false to "Recurrente", true to "Cuotas / BNPL").forEach { (bnpl, label) ->
                    val selected = isInstallmentMode == bnpl
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary.copy(alpha = 0.70f) else Color.Transparent)
                            .clickable { isInstallmentMode = bnpl }
                            .padding(vertical = spacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = label.uppercase(),
                            style = typography.monoLabel.copy(
                                color = if (selected) onColorFor(colors.primary) else colors.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            if (isInstallmentMode) {
                // Provider quick presets
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    BasicText(
                        text = "PLATAFORMA / TARJETA",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        listOf(
                            Triple("Cashea", 3, RecurringFrequency.BIWEEKLY),
                            Triple("Krece", 3, RecurringFrequency.BIWEEKLY),
                            Triple("Tarjeta", 6, RecurringFrequency.MONTHLY),
                            Triple("Otro", 4, RecurringFrequency.BIWEEKLY),
                        ).forEach { (prov, defaultCount, defaultFreq) ->
                            val selected = bnplProvider == prov
                            Box(
                                modifier = Modifier
                                    .clip(shapes.pill)
                                    .background(
                                        if (selected) colors.primary.copy(alpha = 0.70f)
                                        else colors.surfaceVariant.copy(alpha = 0.40f),
                                    )
                                    .clickable {
                                        bnplProvider = prov
                                        bnplCount = defaultCount
                                        bnplFrequency = defaultFreq
                                    }
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                            ) {
                                BasicText(
                                    text = prov,
                                    style = typography.caption.copy(
                                        color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                }

                FormTextField(
                    label = "CONCEPTO DE LA COMPRA",
                    value = bnplConcept,
                    placeholder = "Ej. Zapatos, Teléfono, Mercado...",
                    onValueChange = { bnplConcept = it },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        FormTextField(
                            label = "TOTAL (${selectedAccount?.currency?.value ?: "USD"})",
                            value = bnplTotal,
                            placeholder = "100.00",
                            keyboardType = KeyboardType.Decimal,
                            onValueChange = { bnplTotal = it },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        FormTextField(
                            label = "INICIAL HOY",
                            value = bnplInitial,
                            placeholder = "40.00 (opc.)",
                            keyboardType = KeyboardType.Decimal,
                            onValueChange = { bnplInitial = it },
                        )
                    }
                }

                // Installment count + frequency
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    BasicText(
                        text = "NÚMERO DE CUOTAS Y FRECUENCIA",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        listOf(2, 3, 4, 6, 12).forEach { count ->
                            val selected = bnplCount == count
                            Box(
                                modifier = Modifier
                                    .clip(shapes.pill)
                                    .background(
                                        if (selected) colors.primary.copy(alpha = 0.70f)
                                        else colors.surfaceVariant.copy(alpha = 0.40f),
                                    )
                                    .clickable { bnplCount = count }
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                            ) {
                                BasicText(
                                    text = "${count}x",
                                    style = typography.monoLabel.copy(
                                        color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                                    ),
                                )
                            }
                        }
                        listOf(
                            RecurringFrequency.BIWEEKLY to "Quincenal",
                            RecurringFrequency.MONTHLY to "Mensual",
                        ).forEach { (freq, label) ->
                            val selected = bnplFrequency == freq
                            Box(
                                modifier = Modifier
                                    .clip(shapes.pill)
                                    .background(
                                        if (selected) colors.onSurface
                                        else colors.surfaceVariant.copy(alpha = 0.40f),
                                    )
                                    .clickable { bnplFrequency = freq }
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                            ) {
                                BasicText(
                                    text = label,
                                    style = typography.caption.copy(
                                        color = if (selected) colors.background else colors.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Live BigDecimal installment preview
                val previewTotal = runCatching {
                    com.ionspin.kotlin.bignum.decimal.BigDecimal.parseString(bnplTotal.trim().replace(',', '.'))
                }.getOrNull()
                val previewInitial = if (bnplInitial.isBlank()) {
                    com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO
                } else {
                    runCatching {
                        com.ionspin.kotlin.bignum.decimal.BigDecimal.parseString(bnplInitial.trim().replace(',', '.'))
                    }.getOrNull() ?: com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO
                }
                if (previewTotal != null && previewTotal > previewInitial && selectedAccount != null) {
                    val perInstallment = (previewTotal - previewInitial).divide(
                        com.ionspin.kotlin.bignum.decimal.BigDecimal.fromInt(bnplCount),
                        com.ionspin.kotlin.bignum.decimal.DecimalMode(
                            decimalPrecision = 12,
                            roundingMode = com.ionspin.kotlin.bignum.decimal.RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
                            scale = 2L,
                        ),
                    )
                    val formattedQuota = formatPlainMoney(Money(perInstallment, selectedAccount.currency))
                    val freqWord = if (bnplFrequency == RecurringFrequency.BIWEEKLY) "quincenas" else "meses"
                    BasicText(
                        text = "CUOTA ESTIMADA: $formattedQuota × $bnplCount $freqWord",
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }

                // Account picker
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    BasicText(
                        text = "CUENTA DE PAGO",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        accounts.forEach { acc ->
                            val selected = acc.id == selectedAccountId
                            Box(
                                modifier = Modifier
                                    .clip(shapes.pill)
                                    .background(
                                        if (selected) colors.primary.copy(alpha = 0.70f)
                                        else colors.surfaceVariant.copy(alpha = 0.40f),
                                    )
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                            ) {
                                BasicText(
                                    text = "${acc.name} (${acc.currency.value})",
                                    style = typography.caption.copy(
                                        color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
                }

                FilledButton(
                    label = "Crear plan de cuotas",
                    onClick = {
                        val accId = selectedAccountId ?: return@FilledButton
                        onSaveInstallmentPlan(
                            bnplProvider,
                            bnplConcept,
                            bnplTotal,
                            bnplInitial,
                            bnplCount,
                            bnplFrequency,
                            accId,
                            selectedCategoryId,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    EntryDirection.EXPENSE to "Gasto",
                    EntryDirection.INCOME to "Ingreso",
                ).forEach { (dir, label) ->
                    val selected = direction == dir
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary else Color.Transparent)
                            .clickable { direction = dir }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = label,
                            style = typography.label.copy(
                                color = if (selected) onColorFor(colors.primary) else colors.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            BasicText(text = "NOMBRE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(horizontal = spacing.md, vertical = spacing.md),
            ) {
                if (name.isEmpty()) {
                    BasicText(
                        text = "Ej. Internet, Alquiler, Nómina",
                        style = typography.body.copy(color = colors.onSurfaceVariant),
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            BasicText(
                text = "MONTO (${selectedAccount?.currency?.value ?: "USD"})",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(horizontal = spacing.md, vertical = spacing.md),
            ) {
                if (amount.isEmpty()) {
                    BasicText(text = "0.00", style = typography.title.copy(color = colors.onSurfaceVariant))
                }
                BasicTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = typography.title.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            BasicText(text = "CUENTA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                accounts.forEach { acc ->
                    val selected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary else colors.surfaceVariant)
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = "${acc.name} (${acc.currency.value})",
                            style = typography.label.copy(
                                color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                            ),
                        )
                    }
                }
            }

            BasicText(text = "FRECUENCIA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                listOf(
                    RecurringFrequency.MONTHLY,
                    RecurringFrequency.BIWEEKLY,
                    RecurringFrequency.WEEKLY,
                    RecurringFrequency.DAILY,
                    RecurringFrequency.QUARTERLY,
                    RecurringFrequency.ANNUAL,
                ).forEach { freq ->
                    val selected = freq == selectedFrequency
                    Box(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary else colors.surfaceVariant)
                            .clickable { selectedFrequency = freq }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = frequencyLabel(freq),
                            style = typography.label.copy(
                                color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                            ),
                        )
                    }
                }
            }

            if (matchingCategories.isNotEmpty()) {
                BasicText(text = "CATEGORÍA (OPCIONAL)", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    matchingCategories.take(12).forEach { cat ->
                        val selected = cat.id == selectedCategoryId
                        Box(
                            modifier = Modifier
                                .clip(shapes.pill)
                                .background(if (selected) colors.surface3 else colors.surfaceVariant)
                                .clickable { selectedCategoryId = if (selected) null else cat.id }
                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                        ) {
                            BasicText(
                                text = cat.name,
                                style = typography.label.copy(
                                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
            }

            FilledButton(
                label = "Guardar recurrente",
                onClick = {
                    val accId = selectedAccountId ?: return@FilledButton
                    onSave(name, amount, direction, accId, selectedCategoryId, selectedFrequency)
                },
                enabled = name.isNotBlank() && amount.isNotBlank() && selectedAccountId != null,
                modifier = Modifier.fillMaxWidth(),
            )
            }
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun FormTextField(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val shapes = NoMoneyTheme.shapes
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(text = label, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            if (value.isEmpty()) {
                BasicText(text = placeholder, style = typography.body.copy(color = colors.onSurfaceVariant))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditRecurringSheetContent(
    item: RecurringRowItem,
    categories: List<Category>,
    errorMessage: String?,
    onSave: (
        name: String,
        amount: String,
        categoryId: String?,
        frequency: RecurringFrequency,
    ) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var name by remember(item.id) { mutableStateOf(item.name) }
    var amount by remember(item.id) { mutableStateOf(item.amount.amount.toStringExpanded()) }
    var selectedCategoryId by remember(item.id) { mutableStateOf(item.categoryId) }
    var selectedFrequency by remember(item.id) { mutableStateOf(item.frequency) }

    val matchingCategories = remember(categories, item.direction) {
        categories.filter { cat ->
            when (item.direction) {
                EntryDirection.EXPENSE -> cat.kind == CategoryKind.EXPENSE || cat.kind == CategoryKind.BOTH
                EntryDirection.INCOME -> cat.kind == CategoryKind.INCOME || cat.kind == CategoryKind.BOTH
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        BasicText(text = "NOMBRE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        BasicText(
            text = "MONTO (${item.amount.currency.value})",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            BasicTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = typography.title.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        BasicText(text = "FRECUENCIA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            listOf(
                RecurringFrequency.MONTHLY,
                RecurringFrequency.BIWEEKLY,
                RecurringFrequency.WEEKLY,
                RecurringFrequency.DAILY,
                RecurringFrequency.QUARTERLY,
                RecurringFrequency.ANNUAL,
            ).forEach { freq ->
                val selected = freq == selectedFrequency
                Box(
                    modifier = Modifier
                        .clip(shapes.pill)
                        .background(if (selected) colors.primary else colors.surfaceVariant)
                        .clickable { selectedFrequency = freq }
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                ) {
                    BasicText(
                        text = frequencyLabel(freq),
                        style = typography.label.copy(
                            color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                        ),
                    )
                }
            }
        }

        if (matchingCategories.isNotEmpty()) {
            BasicText(text = "CATEGORÍA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                matchingCategories.take(12).forEach { cat ->
                    val selected = cat.id == selectedCategoryId
                    Box(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(if (selected) colors.surface3 else colors.surfaceVariant)
                            .clickable { selectedCategoryId = if (selected) null else cat.id }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = cat.name,
                            style = typography.label.copy(
                                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
        }

        FilledButton(
            label = "Guardar cambios",
            onClick = { onSave(name, amount, selectedCategoryId, selectedFrequency) },
            enabled = name.isNotBlank() && amount.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

private fun frequencyLabel(frequency: RecurringFrequency): String = when (frequency) {
    RecurringFrequency.DAILY -> "Diario"
    RecurringFrequency.WEEKLY -> "Semanal"
    RecurringFrequency.BIWEEKLY -> "Quincenal"
    RecurringFrequency.MONTHLY -> "Mensual"
    RecurringFrequency.QUARTERLY -> "Trimestral"
    RecurringFrequency.SEMIANNUAL -> "Semestral"
    RecurringFrequency.ANNUAL -> "Anual"
}

private fun formatSignedMoney(money: Money, isIncome: Boolean): String {
    val formatted = MoneyDisplayFormatter.format(money)
    val sign = if (isIncome) "+" else "−"
    return "$sign${formatted.symbol} ${formatted.amount}"
}

private fun formatPlainMoney(money: Money): String {
    val formatted = MoneyDisplayFormatter.format(money)
    return "${formatted.symbol} ${formatted.amount}"
}
