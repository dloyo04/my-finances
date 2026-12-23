package com.nomoney.feature.goals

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
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.Plus
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.goals.domain.GoalListItem
import com.nomoney.goals.domain.GoalState
import com.nomoney.ledger.domain.Account
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.detail.DetailRow
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import com.nomoney.ui.modal.NothingFullScreenForm
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private val cardInternalPadding: Dp = 20.dp
private val headerButtonSize: Dp = 40.dp
private val badgeCircleSize: Dp = 38.dp
private val heroAmountSize = 36.sp
private val cardAmountSize = 26.sp

@Composable
fun GoalsRoute(
    onBack: () -> Unit = {},
    viewModel: GoalsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current
    androidx.compose.runtime.LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { feedback.error(it) }
    }
    GoalsScreen(
        state = state,
        onBack = onBack,
        onSelectFilter = viewModel::selectFilter,
        onCreateGoal = { name, rawTarget, currencyCode, linkedAccountId, targetDate, onSuccess ->
            viewModel.create(name, rawTarget, currencyCode, linkedAccountId, targetDate) {
                feedback.success("Meta creada")
                onSuccess()
            }
        },
        onEditGoal = { goalId, name, rawTarget, currencyCode, linkedAccountId, targetDate, onSuccess ->
            viewModel.edit(goalId, name, rawTarget, currencyCode, linkedAccountId, targetDate) {
                feedback.success("Meta actualizada")
                onSuccess()
            }
        },
        onContribute = { goalId, currency, rawAmount, isWithdrawal, note, onSuccess ->
            viewModel.contribute(goalId, currency, rawAmount, isWithdrawal, note) {
                feedback.success(if (isWithdrawal) "Retiro registrado" else "Aporte registrado")
                onSuccess()
            }
        },
        onArchiveGoal = { goalId ->
            viewModel.archive(goalId)
            feedback.delete("Meta archivada")
        },
        onClearMessage = viewModel::clearMessage,
    )
}

@Composable
fun GoalsScreen(
    state: GoalsUiState,
    onBack: () -> Unit,
    onSelectFilter: (GoalsFilter) -> Unit,
    onCreateGoal: (
        name: String,
        rawTarget: String,
        currencyCode: CurrencyCode,
        linkedAccountId: String?,
        targetDate: LocalDate?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onEditGoal: (
        goalId: String,
        name: String,
        rawTarget: String,
        currencyCode: CurrencyCode,
        linkedAccountId: String?,
        targetDate: LocalDate?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onContribute: (
        goalId: String,
        currency: CurrencyCode,
        rawAmount: String,
        isWithdrawal: Boolean,
        note: String,
        onSuccess: () -> Unit,
    ) -> Unit,
    onArchiveGoal: (String) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var showCreateSheet by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<GoalListItem?>(null) }
    var detailGoal by remember { mutableStateOf<GoalEnrichedItem?>(null) }

    val visibleGoals = remember(state.goals, state.filter) {
        state.goals.filter { it.item.state == state.filter.state }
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
                                text = "METAS",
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

            item(key = "hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    BasicText(
                        text = "AHORRADO EN METAS ACTIVAS (${state.baseCurrency.value})",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = formatMoneyPlain(state.activeSavedTotal),
                        style = typography.display.copy(
                            fontSize = heroAmountSize,
                            color = colors.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.goals.any { it.item.state == GoalState.Active && it.item.currentAmount == null }) {
                        BasicText(
                            text = "Total parcial: hay metas con progreso no disponible",
                            style = typography.caption.copy(color = colors.onSurfaceVariant),
                        )
                    }
                    val targetText = if (state.activeTargetTotal.amount > BigDecimal.ZERO) {
                        " de ${formatMoneyPlain(state.activeTargetTotal)} objetivo"
                    } else {
                        ""
                    }
                    BasicText(
                        text = "${state.activeCount} activas · ${state.completedCount} completadas$targetText",
                        style = typography.caption.copy(color = colors.onSurfaceVariant),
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
                    GoalsFilter.entries.forEach { tab ->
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

            if (visibleGoals.isEmpty() && !state.isLoading) {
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
                            icon = PhosphorIcons.Regular.PiggyBank,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            size = 36.dp,
                        )
                        BasicText(
                            text = "Sin metas en esta sección",
                            style = typography.title.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = "Crea una meta manual con aportes periódicos o vincula una cuenta para medir tu proyección real.",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                        if (state.filter == GoalsFilter.ACTIVE) {
                            FilledButton(
                                label = "Crear primera meta",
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
                items(items = visibleGoals, key = { it.item.goalId }) { enriched ->
                    GoalCard(
                        enriched = enriched,
                        onOpenDetail = {
                            onClearMessage()
                            detailGoal = enriched
                        },
                        onContributeClick = {
                            onClearMessage()
                            contributingGoal = enriched.item
                        },
                        onArchiveClick = { onArchiveGoal(enriched.item.goalId) },
                    )
                }
            }
        }

        NothingFullScreenForm(
            visible = showCreateSheet,
            title = "NUEVA META",
            onDismiss = { showCreateSheet = false },
        ) {
            CreateGoalSheetContent(
                defaultCurrency = state.baseCurrency,
                accounts = state.activeAccounts,
                errorMessage = state.errorMessage,
                onSave = { name, target, currency, linkedAccountId, targetDate ->
                    onCreateGoal(name, target, currency, linkedAccountId, targetDate) {
                        showCreateSheet = false
                    }
                },
            )
        }

        val currentGoal = contributingGoal
        NoMoneyBottomSheet(
            visible = currentGoal != null,
            onDismiss = { contributingGoal = null },
        ) {
            if (currentGoal != null) {
                ContributeSheetContent(
                    goal = currentGoal,
                    errorMessage = state.errorMessage,
                    onSave = { rawAmount, isWithdrawal, note ->
                        onContribute(
                            currentGoal.goalId,
                            currentGoal.targetAmount.currency,
                            rawAmount,
                            isWithdrawal,
                            note,
                        ) {
                            contributingGoal = null
                        }
                    },
                )
            }
        }

        // Goal Detail + Contribution History + Inline Edit Sheet
        val currentDetail = detailGoal
        NoMoneyBottomSheet(
            visible = currentDetail != null,
            onDismiss = { detailGoal = null },
        ) {
            if (currentDetail != null) {
                GoalDetailAndEditSheetContent(
                    enriched = currentDetail,
                    accounts = state.activeAccounts,
                    errorMessage = state.errorMessage,
                    onSaveEdit = { newName, newTarget ->
                        val linkedId = currentDetail.item.linkedAccountName?.let { accName ->
                            state.activeAccounts.firstOrNull { it.name == accName }?.id
                        }
                        onEditGoal(
                            currentDetail.item.goalId,
                            newName,
                            newTarget,
                            currentDetail.item.targetAmount.currency,
                            linkedId,
                            currentDetail.item.targetDate,
                        ) {
                            detailGoal = null
                        }
                    },
                    onOpenContribute = {
                        detailGoal = null
                        contributingGoal = currentDetail.item
                    },
                )
            }
        }
    }
}

@Composable
private fun GoalCard(
    enriched: GoalEnrichedItem,
    onOpenDetail: () -> Unit,
    onContributeClick: () -> Unit,
    onArchiveClick: () -> Unit,
) {
    val goal = enriched.item
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    val percentInt = goal.percentComplete?.toStringExpanded()?.substringBefore('.')?.toIntOrNull() ?: 0
    val fillFraction = (percentInt / 100f).coerceIn(0f, 1f)

    val progressColor = when {
        goal.state == GoalState.Completed -> semantic.income.fg
        goal.isOverdue -> colors.primary
        else -> colors.onSurface
    }
    val badgeText = when {
        goal.state == GoalState.Completed -> "COMPLETADA"
        goal.state == GoalState.Archived -> "ARCHIVADA"
        goal.percentComplete == null -> "NO DISPONIBLE"
        goal.isOverdue -> "VENCIDA"
        else -> "$percentInt%"
    }
    val badgeBg = when {
        goal.isOverdue -> colors.primary
        else -> colors.surfaceVariant
    }
    val badgeFg = when {
        goal.state == GoalState.Completed -> semantic.income.fg
        goal.isOverdue -> onColorFor(colors.primary)
        else -> colors.onSurface
    }
    val initials = goal.name.trim().take(2).uppercase().ifEmpty { "MT" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(colors.surface.copy(alpha = 0.40f))
            .clickable(onClick = onOpenDetail)
            .padding(cardInternalPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(badgeCircleSize)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f)),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text = initials, style = typography.monoLabel.copy(color = colors.onSurface))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = goal.name,
                    style = typography.title.copy(color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val linkedName = goal.linkedAccountName
                BasicText(
                    text = if (linkedName != null) {
                        "VINCULADA · ${linkedName.uppercase()}"
                    } else {
                        "AHORRO MANUAL · ${enriched.contributions.size} APORTES"
                    },
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(badgeBg)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            ) {
                BasicText(text = badgeText, style = typography.monoLabel.copy(color = badgeFg))
            }
        }

        // Amount + Remaining callout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = goal.currentAmount?.let { formatMoneyPlain(it) } ?: "Progreso no disponible",
                    style = typography.display.copy(
                        fontSize = cardAmountSize,
                        color = if (goal.state == GoalState.Completed) semantic.income.fg else colors.onSurface,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = "de ${formatMoneyPlain(goal.targetAmount)}",
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
            if (goal.state == GoalState.Active && enriched.remainingAmount != null && enriched.remainingAmount.amount > BigDecimal.ZERO) {
                Column(horizontalAlignment = Alignment.End) {
                    BasicText(text = "FALTAN", style = typography.monoLabel.copy(color = colors.onSurface3))
                    BasicText(
                        text = formatMoneyPlain(enriched.remainingAmount),
                        style = typography.bodyStrong.copy(color = colors.onSurfaceVariant),
                    )
                }
            }
        }

        if (goal.currentAmount == null) {
            BasicText(
                text = "Revisa las monedas de los aportes o la cuenta vinculada",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }

        // Smooth rounded progress bar
        if (goal.percentComplete != null) Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(shapes.pill)
                .background(colors.surfaceVariant.copy(alpha = 0.40f)),
        ) {
            if (fillFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction.coerceAtLeast(0.04f))
                        .height(8.dp)
                        .clip(shapes.pill)
                        .background(progressColor),
                )
            }
        }

        // Projection & Pace analytics strip (powered by GetGoalProjectionUseCase)
        val projectionLine = buildString {
            enriched.averageMonthlyContribution?.let { avg ->
                append("Ritmo: ${formatMoneyPlain(avg)}/mes")
                enriched.estimatedCompletionDate?.let { eta -> append(" · Est. $eta") }
            } ?: enriched.requiredMonthlyToHitTarget?.let { req ->
                append("Para llegar a tiempo: ${formatMoneyPlain(req)}/mes")
            } ?: goal.targetDate?.let { date ->
                append("Fecha objetivo: $date")
            }
        }
        if (projectionLine.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.formCard)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = projectionLine,
                    style = typography.caption.copy(color = colors.onSurface),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretRight,
                    contentDescription = "Ver detalle",
                    tint = colors.onSurface3,
                    size = 14.dp,
                )
            }
        }

        if (goal.state != GoalState.Archived) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (goal.linkedAccountName == null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shapes.pill)
                            .background(colors.primary)
                            .clickable(onClick = onContributeClick)
                            .padding(vertical = spacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "+ Aportar",
                            style = typography.label.copy(color = onColorFor(colors.primary)),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shapes.pill)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f))
                        .clickable(onClick = onArchiveClick)
                        .padding(vertical = spacing.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.Archive,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        size = 14.dp,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    BasicText(
                        text = "Archivar",
                        style = typography.label.copy(color = colors.onSurfaceVariant),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalDetailAndEditSheetContent(
    enriched: GoalEnrichedItem,
    accounts: List<Account>,
    errorMessage: String?,
    onSaveEdit: (newName: String, newTarget: String) -> Unit,
    onOpenContribute: () -> Unit,
) {
    val goal = enriched.item
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var editing by remember(goal.goalId) { mutableStateOf(false) }
    var nameInput by remember(goal.goalId) { mutableStateOf(goal.name) }
    var targetInput by remember(goal.goalId) { mutableStateOf(goal.targetAmount.amount.toStringExpanded()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = if (editing) "Editar meta" else goal.name,
                style = typography.headline.copy(color = colors.onSurface),
                modifier = Modifier.weight(1f),
            )
            if (goal.state != GoalState.Archived) {
                Box(
                    modifier = Modifier
                        .clip(shapes.pill)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f))
                        .clickable { editing = !editing }
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                ) {
                    BasicText(
                        text = if (editing) "VER HISTORIAL" else "EDITAR",
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                }
            }
        }

        if (editing) {
            BasicText(text = "NOMBRE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(horizontal = spacing.md, vertical = spacing.md),
            ) {
                BasicTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            BasicText(
                text = "OBJETIVO (${goal.targetAmount.currency.value})",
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
                    value = targetInput,
                    onValueChange = { targetInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = typography.title.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (errorMessage != null) {
                BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
            }

            FilledButton(
                label = "Guardar cambios",
                onClick = { onSaveEdit(nameInput, targetInput) },
                enabled = nameInput.isNotBlank() && targetInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            BasicText(
                text = "${goal.currentAmount?.let { formatMoneyPlain(it) } ?: "Progreso no disponible"} / ${formatMoneyPlain(goal.targetAmount)}",
                style = typography.display.copy(fontSize = 28.sp, color = colors.onSurface),
            )

            if (goal.linkedAccountName == null && goal.state != GoalState.Archived) {
                FilledButton(
                    label = "+ Registrar aporte o retiro",
                    onClick = onOpenContribute,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            BasicText(
                text = "HISTORIAL DE APORTES (${enriched.contributions.size})",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )

            if (enriched.contributions.isEmpty()) {
                BasicText(
                    text = if (goal.linkedAccountName != null) {
                        "Esta meta refleja automáticamente el saldo de ${goal.linkedAccountName}."
                    } else {
                        "Aún no has registrado aportes manuales en esta meta."
                    },
                    style = typography.body.copy(color = colors.onSurfaceVariant),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    enriched.contributions.take(20).forEach { contrib ->
                        val isPositive = contrib.delta.amount >= BigDecimal.ZERO
                        val dateText = contrib.createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.formCard)
                                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                                .padding(horizontal = spacing.lg, vertical = spacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    text = contrib.note?.takeIf { it.isNotBlank() }
                                        ?: if (isPositive) "Aporte manual" else "Retiro",
                                    style = typography.bodyStrong.copy(color = colors.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = dateText,
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                            }
                            BasicText(
                                text = (if (isPositive) "+" else "−") + formatMoneyPlain(
                                    contrib.delta.copy(amount = contrib.delta.amount.abs()),
                                ),
                                style = typography.bodyStrong.copy(
                                    color = if (isPositive) semantic.income.fg else semantic.expense.fg,
                                ),
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateGoalSheetContent(
    defaultCurrency: CurrencyCode,
    accounts: List<Account>,
    errorMessage: String?,
    onSave: (
        name: String,
        rawTarget: String,
        currency: CurrencyCode,
        linkedAccountId: String?,
        targetDate: LocalDate?,
    ) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var isLinkedMode by remember { mutableStateOf(false) }
    var selectedCurrency by remember { mutableStateOf(defaultCurrency) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var targetDate by remember {
        mutableStateOf<LocalDate?>(
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.plus(DatePeriod(months = 6)),
        )
    }
    val openDatePicker = rememberGoalDatePickerLauncher(targetDate) { targetDate = it }

    val effectiveCurrency = if (isLinkedMode) {
        accounts.firstOrNull { it.id == selectedAccountId }?.currency ?: selectedCurrency
    } else {
        selectedCurrency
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
            if (name.isEmpty()) {
                BasicText(
                    text = "Ej. Fondo de emergencia, Viaje",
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

        if (accounts.isNotEmpty()) {
            BasicText(text = "TIPO DE SEGUIMIENTO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(false to "Manual", true to "Cuenta vinculada").forEach { (linked, label) ->
                    val selected = isLinkedMode == linked
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary else Color.Transparent)
                            .clickable { isLinkedMode = linked }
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
        }

        if (isLinkedMode && accounts.isNotEmpty()) {
            BasicText(text = "CUENTA VINCULADA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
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
        } else {
            BasicText(text = "MONEDA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                    val selected = selectedCurrency.value == code
                    Box(
                        modifier = Modifier
                            .clip(shapes.pill)
                            .background(if (selected) colors.primary else colors.surfaceVariant)
                            .clickable { selectedCurrency = CurrencyCode(code) }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = code,
                            style = typography.label.copy(
                                color = if (selected) onColorFor(colors.primary) else colors.onSurface,
                            ),
                        )
                    }
                }
            }
        }

        BasicText(
            text = "OBJETIVO (${effectiveCurrency.value})",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            if (target.isEmpty()) {
                BasicText(text = "0.00", style = typography.title.copy(color = colors.onSurfaceVariant))
            }
            BasicTextField(
                value = target,
                onValueChange = { target = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = typography.title.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        DetailRow(
            label = "PLAZO ESTIMADO",
            value = targetDate?.toString() ?: "Sin fecha",
            showDivider = false,
            onClick = openDatePicker,
            trailing = {
                if (targetDate != null) {
                    TextButton(label = "Sin fecha", onClick = { targetDate = null })
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (errorMessage != null) {
            BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
        }

        FilledButton(
            label = "Crear meta",
            onClick = {
                onSave(
                    name,
                    target,
                    effectiveCurrency,
                    if (isLinkedMode) selectedAccountId else null,
                    targetDate,
                )
            },
            enabled = name.isNotBlank() && target.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun ContributeSheetContent(
    goal: GoalListItem,
    errorMessage: String?,
    onSave: (rawAmount: String, isWithdrawal: Boolean, note: String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    var isWithdrawal by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = goal.name,
            style = typography.headline.copy(color = colors.onSurface),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.pill)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(false to "Aportar", true to "Retirar").forEach { (withdraw, label) ->
                val selected = isWithdrawal == withdraw
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shapes.pill)
                        .background(if (selected) colors.primary else Color.Transparent)
                        .clickable { isWithdrawal = withdraw }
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

        BasicText(
            text = "MONTO (${goal.targetAmount.currency.value})",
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

        // Quick-amount chips (+10, +25, +50, +100)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("10", "25", "50", "100").forEach { preset ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shapes.pill)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f))
                        .clickable { amount = preset }
                        .padding(vertical = spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(text = "+$preset", style = typography.monoLabel.copy(color = colors.onSurface))
                }
            }
        }

        BasicText(text = "NOTA (OPCIONAL)", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .background(colors.surfaceVariant.copy(alpha = 0.40f))
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            if (note.isEmpty()) {
                BasicText(
                    text = "Ej. Ahorro quincenal",
                    style = typography.body.copy(color = colors.onSurfaceVariant),
                )
            }
            BasicTextField(
                value = note,
                onValueChange = { note = it },
                singleLine = true,
                textStyle = typography.body.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (errorMessage != null) {
            BasicText(text = errorMessage, style = typography.caption.copy(color = semantic.expense.fg))
        }

        FilledButton(
            label = if (isWithdrawal) "Registrar retiro" else "Registrar aporte",
            onClick = { onSave(amount, isWithdrawal, note) },
            enabled = amount.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

private fun formatMoneyPlain(money: Money): String {
    val formatted = MoneyDisplayFormatter.format(money)
    return "${formatted.symbol} ${formatted.amount}"
}
