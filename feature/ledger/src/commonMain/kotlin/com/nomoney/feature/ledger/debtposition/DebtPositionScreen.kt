package com.nomoney.feature.ledger.debtposition

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.PencilSimple
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.domain.DebtPosition
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.chip.Chip
import com.nomoney.ui.modal.AlertTone
import com.nomoney.ui.modal.NoMoneyAlertDialog
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.ui.icon.NoMoneyIcon
import kotlinx.datetime.LocalDate

/** Standard Nothing OS sub-screen circular back disc (`40dp`, matching Budgets/Goals/Reports). */
private val debtHeaderButtonSize: Dp = 40.dp

/** Header red status dot diameter (`6dp`). */
private val debtStatusDotSize: Dp = 6.dp

/** Active tab indicator dot diameter (`4dp`). */
private val debtActiveTabDotSize: Dp = 4.dp

/** Calibrated gap between Nothing tab label and active dot (`3dp`). */
private val debtTabDotGap: Dp = 3.dp

/** A caller-supplied commitment and its current position; no balances are calculated here. */
data class DebtPositionItem(
    val commitment: DebtCommitment,
    val position: DebtPosition,
)

private enum class DebtDirectionFilter(val label: String) {
    ALL("TODOS"),
    OWE("POR PAGAR"),
    OWED_TO_ME("POR COBRAR"),
}

internal fun formatDebtMoney(money: Money, privacyHidden: Boolean): String {
    val formatted = MoneyDisplayFormatter.format(money)
    if (privacyHidden) return "${formatted.symbol} •••"
    val sign = if (formatted.sign == MoneySign.NEGATIVE) "−" else ""
    return "$sign${formatted.symbol} ${formatted.amount}"
}

internal fun formatDebtShortDate(date: LocalDate): String {
    val month = when (date.monthNumber) {
        1 -> "ENE"
        2 -> "FEB"
        3 -> "MAR"
        4 -> "ABR"
        5 -> "MAY"
        6 -> "JUN"
        7 -> "JUL"
        8 -> "AGO"
        9 -> "SEP"
        10 -> "OCT"
        11 -> "NOV"
        12 -> "DIC"
        else -> ""
    }
    return "${date.dayOfMonth.toString().padStart(2, '0')} $month ${date.year}"
}

private fun commitmentStatusLabel(position: DebtPosition): String = when {
    position.credit.amount > BigDecimal.ZERO -> "SALDO A FAVOR"
    position.delivered.amount.compareTo(BigDecimal.ZERO) == 0 -> "SIN ENTREGAR"
    position.outstanding.amount.compareTo(BigDecimal.ZERO) == 0 &&
        position.undelivered.amount.compareTo(BigDecimal.ZERO) == 0 -> "AL DÍA"
    position.undelivered.amount > BigDecimal.ZERO -> "ENTREGA PARCIAL"
    else -> "PENDIENTE"
}

/**
 * Flat Nothing OS Commitments screen directly on the dot-matrix canvas (zero card boxes,
 * zero nested surfaces, minimal buttons — matching `PendingDraftsScreen` & `CategoriesScreen`).
 */
@Composable
fun DebtPositionListScreen(
    items: List<DebtPositionItem>,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onSelect: (String) -> Unit,
    onViewLegacy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val style = LocalSurfaceStyle.current
    val privacyHidden = LocalPrivacyHidden.current
    var filter by rememberSaveable { mutableStateOf(DebtDirectionFilter.ALL) }

    val payableTotals = remember(items) {
        summarizeOutstandingByCurrency(items.filter { it.commitment.direction == DebtDirection.OWE })
    }
    val receivableTotals = remember(items) {
        summarizeOutstandingByCurrency(items.filter { it.commitment.direction == DebtDirection.OWED_TO_ME })
    }
    val visibleItems = remember(items, filter) {
        when (filter) {
            DebtDirectionFilter.ALL -> items
            DebtDirectionFilter.OWE -> items.filter { it.commitment.direction == DebtDirection.OWE }
            DebtDirectionFilter.OWED_TO_ME -> items.filter { it.commitment.direction == DebtDirection.OWED_TO_ME }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xxl),
    ) {
        // Header: [CaretLeft] + 6dp Signal Red dot + Ndot57 "DEUDAS" + HeaderCreatePill("Crear")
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
                        .size(debtHeaderButtonSize)
                        .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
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
                    Box(modifier = Modifier.size(debtStatusDotSize).background(colors.primary, CircleShape))
                    BasicText(
                        text = "DEUDAS",
                        style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                    )
                }
            }

            HeaderCreatePill(
                label = "Crear",
                onClick = onCreate,
            )
        }

        // Flat Position Summary directly on dot-matrix canvas between dotted hairlines
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            NothingDottedHorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DebtPositionColumn(
                    label = "POR PAGAR",
                    prefix = "↓",
                    totals = payableTotals,
                    accentColor = if (payableTotals.isNotEmpty()) colors.primary else colors.onSurface3,
                    privacyHidden = privacyHidden,
                    onClick = {
                        filter = if (filter == DebtDirectionFilter.OWE) DebtDirectionFilter.ALL else DebtDirectionFilter.OWE
                    },
                    modifier = Modifier.weight(1f),
                )
                NothingDottedVerticalDivider(modifier = Modifier.fillMaxHeight().padding(horizontal = spacing.md))
                DebtPositionColumn(
                    label = "POR COBRAR",
                    prefix = "↑",
                    totals = receivableTotals,
                    accentColor = if (receivableTotals.isNotEmpty()) semantic.income.fg else colors.onSurface3,
                    privacyHidden = privacyHidden,
                    onClick = {
                        filter = if (filter == DebtDirectionFilter.OWED_TO_ME) DebtDirectionFilter.ALL else DebtDirectionFilter.OWED_TO_ME
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            NothingDottedHorizontalDivider()
            BasicText(
                text = "Crear un compromiso no mueve saldo. Solo las entregas y pagos reales afectan la cuenta vinculada.",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }

        // Borderless Filter Tabs (4dp Signal Red active dot) + borderless text link to legacy records
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                DebtDirectionFilter.entries.forEach { entry ->
                    val selected = filter == entry
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { filter = entry },
                            )
                            .padding(vertical = spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(debtTabDotGap),
                    ) {
                        BasicText(
                            text = entry.label,
                            style = typography.monoLabel.copy(
                                fontSize = 10.sp,
                                color = if (selected) colors.onSurface else colors.onSurface3,
                            ),
                        )
                        if (selected) {
                            Box(modifier = Modifier.size(debtActiveTabDotSize).background(colors.primary, CircleShape))
                        } else {
                            Spacer(modifier = Modifier.size(debtActiveTabDotSize))
                        }
                    }
                }
            }

            BasicText(
                text = "ANTERIORES →",
                style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onViewLegacy,
                ),
            )
        }

        // Flat Commitments Timeline directly on dot-matrix canvas (zero card wrapper)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "COMPROMISOS",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = "${visibleItems.size.toString().padStart(2, '0')} REGISTROS",
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
            }
            NothingDottedHorizontalDivider()

            AnimatedContent(
                targetState = visibleItems,
                transitionSpec = {
                    fadeIn(tween(motion.quick, easing = motion.enter)) togetherWith
                        fadeOut(tween(motion.quick, easing = motion.exit))
                },
                label = "debtCommitmentsList",
            ) { animatedItems ->
                if (animatedItems.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText(
                            text = "TODO AL DÍA",
                            style = typography.monoLabel.copy(color = colors.primary),
                        )
                        BasicText(
                            text = if (items.isEmpty()) "Sin compromisos activos" else "Sin compromisos en este filtro",
                            style = typography.title.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = "Registra un acuerdo sin mover tu dinero disponible y vincula cada entrega o pago real cuando ocurra.",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        animatedItems.forEach { item ->
                            val isOwe = item.commitment.direction == DebtDirection.OWE
                            val accent = if (isOwe) colors.primary else semantic.income.fg
                            val statusText = commitmentStatusLabel(item.position)
                            val statusColor = when {
                                item.position.credit.amount > BigDecimal.ZERO -> semantic.income.fg
                                item.position.outstanding.amount > BigDecimal.ZERO -> accent
                                else -> colors.onSurface3
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(item.commitment.id) }
                                    .padding(vertical = spacing.md),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = "${if (isOwe) "↓ ME PRESTAN" else "↑ PRESTO"} · ${item.commitment.promised.currency.value}",
                                        style = typography.monoLabel.copy(color = accent),
                                    )
                                    BasicText(
                                        text = statusText,
                                        style = typography.monoLabel.copy(fontSize = 9.sp, color = statusColor),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = item.commitment.counterpartyName,
                                        style = typography.bodyStrong.copy(color = colors.onSurface),
                                        modifier = Modifier.weight(1f).padding(end = spacing.md),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    ) {
                                        BasicText(
                                            text = formatDebtMoney(item.position.outstanding, privacyHidden),
                                            style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                                            maxLines = 1,
                                        )
                                        NoMoneyIcon(
                                            icon = PhosphorIcons.Regular.CaretRight,
                                            contentDescription = null,
                                            tint = colors.onSurface3,
                                            size = 15.dp,
                                        )
                                    }
                                }
                                val metaText = buildString {
                                    append("ACORDADO ${formatDebtMoney(item.position.promised, privacyHidden)}")
                                    if (item.position.undelivered.amount > BigDecimal.ZERO) {
                                        append(" · POR ENTREGAR ${formatDebtMoney(item.position.undelivered, privacyHidden)}")
                                    }
                                    if (item.position.credit.amount > BigDecimal.ZERO) {
                                        append(" · A FAVOR ${formatDebtMoney(item.position.credit, privacyHidden)}")
                                    }
                                }
                                BasicText(
                                    text = metaText,
                                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            NothingDottedHorizontalDivider()
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(dockClearance + spacing.xl))
    }
}

@Composable
private fun DebtPositionColumn(
    label: String,
    prefix: String,
    totals: List<Money>,
    accentColor: Color,
    privacyHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    Column(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BasicText(
            text = "$prefix $label",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            maxLines = 1,
        )
        if (totals.isEmpty()) {
            BasicText(
                text = if (privacyHidden) "•••" else "0.00",
                style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface3),
                maxLines = 1,
            )
        } else {
            totals.forEach { money ->
                BasicText(
                    text = formatDebtMoney(money, privacyHidden),
                    style = typography.display.copy(fontSize = 16.sp, color = accentColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun summarizeOutstandingByCurrency(items: List<DebtPositionItem>): List<Money> =
    items.groupBy { it.position.outstanding.currency }
        .map { (currency, group) ->
            val sum = group.fold(BigDecimal.ZERO) { acc, item -> acc + item.position.outstanding.amount }
            Money(sum, currency)
        }
        .filter { it.amount > BigDecimal.ZERO }

/**
 * Flat Nothing OS Commitment Detail screen directly on the dot-matrix canvas (zero card boxes).
 * The edit callback receives the linked ledger entry ID, not the debt movement ID.
 */
@Composable
fun DebtPositionDetailScreen(
    commitment: DebtCommitment,
    position: DebtPosition,
    movements: List<DebtMovement>,
    onBack: () -> Unit,
    onDelivery: (String) -> Unit,
    onRepayment: (String) -> Unit,
    onEditMovement: (String) -> Unit,
    modifier: Modifier = Modifier,
    movementDates: Map<String, LocalDate> = emptyMap(),
    onEditCommitment: () -> Unit = {},
    onArchiveCommitment: () -> Unit = {},
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val style = LocalSurfaceStyle.current
    val privacyHidden = LocalPrivacyHidden.current
    val isOwe = commitment.direction == DebtDirection.OWE
    val statusText = commitmentStatusLabel(position)
    var confirmingArchive by rememberSaveable(commitment.id) { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xxl),
    ) {
        // Header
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
                        .size(debtHeaderButtonSize)
                        .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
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
                    Box(modifier = Modifier.size(debtStatusDotSize).background(colors.primary, CircleShape))
                    BasicText(
                        text = "COMPROMISO",
                        style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(debtHeaderButtonSize)
                    .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
                    .clickable(onClick = onEditCommitment),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.PencilSimple,
                    contentDescription = "Editar compromiso",
                    tint = colors.onSurface,
                    size = 18.dp,
                )
            }
        }

        // Borderless Hero Position
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "${directionLabel(commitment.direction).uppercase()} · ${commitment.promised.currency.value}",
                    style = typography.monoLabel.copy(color = if (isOwe) colors.primary else semantic.income.fg),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier
                        .then(style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card))
                        .padding(horizontal = spacing.sm, vertical = spacing.xs),
                ) {
                    Box(
                        modifier = Modifier
                            .size(debtActiveTabDotSize)
                            .background(
                                if (position.credit.amount > BigDecimal.ZERO) semantic.income.fg else colors.primary,
                                CircleShape,
                            ),
                    )
                    BasicText(
                        text = statusText,
                        style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface),
                    )
                }
            }
            BasicText(
                text = commitment.counterpartyName,
                style = typography.headline.copy(color = colors.onSurface),
            )
            Spacer(Modifier.height(spacing.sm))
            BasicText(
                text = if (isOwe) "PENDIENTE DE PAGO REAL" else "PENDIENTE DE COBRO REAL",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            BasicText(
                text = formatDebtMoney(position.outstanding, privacyHidden),
                style = typography.display.copy(fontSize = 34.sp, color = colors.onSurface),
            )
            BasicText(
                text = if (isOwe) "Calculado sobre lo que ya recibiste" else "Calculado sobre lo que ya entregaste",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }

        // Flat Breakdown directly on dot-matrix canvas with dotted hairlines (zero card box)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            NothingDottedHorizontalDivider()
            DebtBreakdownRow("ACORDADO", formatDebtMoney(position.promised, privacyHidden))
            NothingDottedHorizontalDivider()
            DebtBreakdownRow(if (isOwe) "RECIBIDO" else "ENTREGADO", formatDebtMoney(position.delivered, privacyHidden))
            NothingDottedHorizontalDivider()
            DebtBreakdownRow("AÚN NO ENTREGADO", formatDebtMoney(position.undelivered, privacyHidden))
            NothingDottedHorizontalDivider()
            DebtBreakdownRow(if (isOwe) "PAGADO" else "COBRADO", formatDebtMoney(position.repaid, privacyHidden))
            NothingDottedHorizontalDivider()
            DebtBreakdownRow(
                label = if (isOwe) "SALDO A TU FAVOR" else "SALDO A FAVOR CONTRAPARTE",
                value = formatDebtMoney(position.credit, privacyHidden),
                highlight = position.credit.amount > BigDecimal.ZERO,
            )
            NothingDottedHorizontalDivider()
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            HeaderCreatePill(
                label = if (isOwe) "Registrar pago" else "Registrar cobro",
                onClick = { onRepayment(commitment.id) },
            )
            Chip(
                label = "Registrar entrega",
                onClick = { onDelivery(commitment.id) },
            )
        }

        // Flat Linked movements timeline directly on dot-matrix canvas (zero card box)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("MOVIMIENTOS VINCULADOS", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(
                    text = "${movements.size.toString().padStart(2, '0')} REGISTROS",
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
            }
            NothingDottedHorizontalDivider()

            if (movements.isEmpty()) {
                BasicText(
                    text = "Aún no hay entregas ni pagos registrados para este compromiso.",
                    style = typography.body.copy(color = colors.onSurfaceVariant),
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    movements.forEach { movement ->
                        val cashIn = (isOwe && movement.kind == DebtMovementKind.DELIVERY) ||
                            (!isOwe && movement.kind == DebtMovementKind.REPAYMENT)
                        val label = when (movement.kind) {
                            DebtMovementKind.DELIVERY -> if (isOwe) "ENTREGA RECIBIDA" else "ENTREGA REALIZADA"
                            DebtMovementKind.REPAYMENT -> if (isOwe) "PAGO" else "COBRO"
                        }
                        val signPrefix = if (cashIn) "↑ +" else "↓ −"
                        val amountColor = if (cashIn) semantic.income.fg else colors.onSurface
                        val actual = "$signPrefix${formatDebtMoney(movement.actualAmount, privacyHidden)}"
                        val datePrefix = movementDates[movement.id]?.let { "${formatDebtShortDate(it)} · " }.orEmpty()
                        val eqNote = buildString {
                            append(datePrefix)
                            if (movement.actualAmount.currency != movement.commitmentAmount.currency) {
                                append("EQUIV. ${formatDebtMoney(movement.commitmentAmount, privacyHidden)} · ")
                            }
                            append("EDITAR")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditMovement(movement.ledgerEntryId) }
                                .padding(vertical = spacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = spacing.md),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(label, style = typography.bodyStrong.copy(color = colors.onSurface))
                                BasicText(eqNote, style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                BasicText(actual, style = typography.display.copy(fontSize = 15.sp, color = amountColor))
                                NoMoneyIcon(
                                    icon = PhosphorIcons.Regular.CaretRight,
                                    contentDescription = null,
                                    tint = colors.onSurface3,
                                    size = 14.dp,
                                )
                            }
                        }
                        NothingDottedHorizontalDivider()
                    }
                }
            }
        }

        TextButton(
            label = "Archivar compromiso",
            tint = semantic.destructive.fg,
            leadingIcon = PhosphorIcons.Regular.Archive,
            onClick = { confirmingArchive = true },
        )

        Spacer(Modifier.height(dockClearance + spacing.xl))
    }

    NoMoneyAlertDialog(
        visible = confirmingArchive,
        icon = PhosphorIcons.Regular.Archive,
        title = "Archivar compromiso",
        message = "Se retirará el compromiso de la lista activa sin borrar movimientos ni cambiar el saldo de las cuentas.",
        confirmLabel = "Archivar",
        cancelLabel = "Cancelar",
        tone = AlertTone.Destructive,
        onConfirm = {
            confirmingArchive = false
            onArchiveCommitment()
        },
        onDismiss = { confirmingArchive = false },
    )
    }
}

@Composable
private fun DebtBreakdownRow(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val typography = NoMoneyTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        BasicText(
            text = value,
            style = typography.display.copy(
                fontSize = 14.sp,
                color = if (highlight) semantic.income.fg else colors.onSurface,
            ),
        )
    }
}

private fun directionLabel(direction: DebtDirection): String = when (direction) {
    DebtDirection.OWE -> "Tú recibes"
    DebtDirection.OWED_TO_ME -> "Tú entregas"
}
