package com.myfinances.feature.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.PencilSimple
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.Trash
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.color.SemanticColors
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.reporting.domain.TransactionAccounts
import com.myfinances.reporting.domain.TransactionCategorization
import com.myfinances.reporting.domain.TransactionDetail
import com.myfinances.ui.amount.AmountDisplay
import com.myfinances.ui.badge.StatusBadge
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TonalButton
import com.myfinances.ui.chip.Chip
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.detail.DetailRow
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * The Transaction Detail screen. Dumb — a pure function of [state] and its callbacks, with no
 * ViewModel or Koin lookup inside it (the container half is [TransactionDetailRoute]), same
 * container/presentational split every other screen in this module already uses.
 *
 * Unlike [TransactionsListScreen]/[DashboardScreen], this screen is PUSHED rather than a tab root,
 * so its own top bar (with a back affordance) renders in every state — including [TransactionDetailUiState.Loading]
 * and [TransactionDetailUiState.Failed] — rather than only wrapping the populated body.
 */
@Composable
fun TransactionDetailScreen(
    state: TransactionDetailUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit = {},
    onToggleDebtSettled: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val detail = (state as? TransactionDetailUiState.Populated)?.detail
    var confirmingDelete by remember(detail?.id) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        TransactionDetailTopBar(
            onBack = onBack,
            onEdit = onEdit,
            onDeleteClick = {
                if (confirmingDelete) {
                    onDelete()
                } else {
                    confirmingDelete = true
                }
            },
            confirmingDelete = confirmingDelete,
            isArchived = detail?.archivedAt != null,
            isDeletable = detail != null && detail.archivedAt == null,
            // Mirrors the guard `EditTransactionUseCase` enforces server-side (design D3) — an
            // archived or reconciliation-adjustment entry has nothing this affordance could open.
            isEditable = detail != null && detail.archivedAt == null && detail.entryType != EntryType.ADJUSTMENT,
        )
        if (confirmingDelete) {
            val colors = BiyuyoTheme.colors
            val spacing = BiyuyoTheme.spacing
            val typography = BiyuyoTheme.typography
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.xs)
                    .clip(BiyuyoTheme.shapes.pill)
                    .background(BiyuyoTheme.semanticColors.expense.bg ?: colors.primarySoft, BiyuyoTheme.shapes.pill)
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "¿ELIMINAR ESTE MOVIMIENTO?",
                    style = typography.monoLabel.copy(color = BiyuyoTheme.semanticColors.expense.fg),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    BasicText(
                        text = "CANCELAR",
                        modifier = Modifier.clickable { confirmingDelete = false },
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = "CONFIRMAR",
                        modifier = Modifier.clickable { onDelete() },
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
            }
        }
        when (state) {
            // Not a spinner, same reasoning `DashboardScreen.Loading`/`TransactionsListScreen.Loading`
            // already document: the query is one database read, and a spinner that flashes for a
            // few dozen milliseconds is more noticeable than an empty themed surface.
            TransactionDetailUiState.Loading -> Box(modifier = Modifier.weight(1f).fillMaxWidth())
            is TransactionDetailUiState.Populated -> TransactionDetailPopulatedState(
                detail = state.detail,
                onToggleDebtSettled = onToggleDebtSettled,
                modifier = Modifier.weight(1f),
            )
            TransactionDetailUiState.Failed -> TransactionDetailFailedState(
                onRetry = onRetry,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TransactionDetailTopBar(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleteClick: () -> Unit,
    confirmingDelete: Boolean,
    isArchived: Boolean,
    isDeletable: Boolean,
    isEditable: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant, CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(
                icon = PhosphorIcons.Regular.ArrowLeft,
                contentDescription = TransactionDetailLabels.BACK_CONTENT_DESCRIPTION,
                tint = colors.onSurface,
                size = 16.dp,
            )
        }
        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
        BasicText(
            text = TransactionDetailLabels.TITLE.uppercase(),
            modifier = Modifier.weight(1f),
            style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
        )
        if (isArchived) {
            StatusBadge(
                text = TransactionDetailLabels.ARCHIVED_BADGE,
                colors = SemanticColors(fg = colors.onSurfaceVariant, bg = colors.surfaceVariant),
            )
        }
        if (isEditable) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant, CircleShape)
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.PencilSimple,
                    contentDescription = TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION,
                    tint = colors.onSurface,
                    size = 16.dp,
                )
            }
        }
        if (isDeletable) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (confirmingDelete) colors.primary else colors.surfaceVariant,
                        CircleShape,
                    )
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.Trash,
                    contentDescription = "Eliminar movimiento",
                    tint = if (confirmingDelete) onColorFor(colors.primary) else BiyuyoTheme.semanticColors.expense.fg,
                    size = 16.dp,
                )
            }
        }
    }
}

@Composable
private fun TransactionDetailFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = TransactionDetailLabels.FAILED_TITLE,
            style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = TransactionDetailLabels.FAILED_MESSAGE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.RETRY, onClick = onRetry)
    }
}

/**
 * Scrollable: hero + fields card + tags + debt card routinely overflows a phone-height viewport,
 * same "interaction that cannot land" reasoning [DashboardPopulatedState] already documents —
 * `performScrollTo()` needs a surface that actually scrolls.
 */
@Composable
private fun TransactionDetailPopulatedState(
    detail: TransactionDetail,
    onToggleDebtSettled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val semanticColors = BiyuyoTheme.semanticColors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.lg)
            .padding(bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        TransactionDetailHero(detail = detail, semanticColors = semanticColors)
        TransactionDetailFieldsCard(detail = detail)
        if (detail.tags.isNotEmpty()) {
            TransactionDetailTagsRow(tags = detail.tags)
        }
        if (detail.debtInfo != null || detail.reconciliationStatus != ReconciliationStatus.UNRECONCILED) {
            TransactionDetailStatusCard(
                detail = detail,
                onToggleDebtSettled = onToggleDebtSettled,
            )
        }
    }
}

@Composable
private fun TransactionDetailHero(
    detail: TransactionDetail,
    semanticColors: BiyuyoSemanticColors,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val visuals = entryVisuals(detail.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(detail.amount)
    val accounts = detail.accounts

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        AmountDisplay(
            symbol = formatted.symbol,
            amount = formatted.amount,
            sign = formatted.sign.glyph.ifEmpty { null },
            amountStyle = BiyuyoTheme.typography.display.copy(color = visuals.tint),
        )
        if (detail.entryType == EntryType.TRANSFER && accounts is TransactionAccounts.Transfer) {
            val movedFormatted = MoneyDisplayFormatter.format(accounts.movedAmount)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BiyuyoIcon(icon = BiyuyoSemanticIcons.transfer, contentDescription = null, tint = semanticColors.transfer.fg)
                BasicText(
                    text = "${TransactionDetailLabels.TRANSFER_RECEIVED_PREFIX} ${movedFormatted.symbol} ${movedFormatted.amount}",
                    style = BiyuyoTheme.typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
        }
    }
}

/** One row's already-resolved content for [TransactionDetailFieldsCard] — see its own KDoc. */
private data class FieldRow(
    val label: String,
    val value: String,
    val leading: (@Composable () -> Unit)? = null,
    val trailing: (@Composable () -> Unit)? = null,
)

/**
 * The fields card (design "Resolved screen layout" step 3): account row(s), then categorization,
 * then payee/note/date, each omitted per D8 when absent. Built as a plain [FieldRow] list first so
 * `showDivider` (PR3's addition to [DetailRow], not in the design's literal snippet) can be derived
 * from "is this the group's last row" rather than threaded through every branch by hand.
 */
@Composable
private fun TransactionDetailFieldsCard(detail: TransactionDetail, modifier: Modifier = Modifier) {
    val style = LocalSurfaceStyle.current
    val shape = BiyuyoTheme.shapes.card
    val spacing = BiyuyoTheme.spacing
    val semanticColors = BiyuyoTheme.semanticColors
    val fallback = entryVisuals(detail.entryType, semanticColors)

    val rows = buildList {
        when (val accounts = detail.accounts) {
            is TransactionAccounts.Single -> add(
                FieldRow(
                    label = TransactionDetailLabels.ACCOUNT_SINGLE_LABEL,
                    value = TransactionDetailLabels.archivableValue(accounts.name, accounts.isArchived),
                ),
            )
            is TransactionAccounts.Transfer -> {
                add(
                    FieldRow(
                        label = TransactionDetailLabels.ACCOUNT_FROM_LABEL,
                        value = TransactionDetailLabels.archivableValue(accounts.fromName, accounts.fromIsArchived),
                    ),
                )
                add(
                    FieldRow(
                        label = TransactionDetailLabels.ACCOUNT_TO_LABEL,
                        value = TransactionDetailLabels.archivableValue(accounts.toName, accounts.toIsArchived),
                    ),
                )
            }
        }

        when (val categorization = detail.categorization) {
            is TransactionCategorization.Categorized -> {
                val visuals = categoryVisuals(categorization.icon, fallback, semanticColors)
                add(
                    FieldRow(
                        label = TransactionDetailLabels.CATEGORY_LABEL,
                        value = TransactionDetailLabels.archivableValue(categorization.name, categorization.isArchived),
                        leading = { BiyuyoIcon(icon = visuals.icon, contentDescription = null, tint = visuals.tint) },
                    ),
                )
            }
            is TransactionCategorization.Split -> categorization.lines.forEach { line ->
                val visuals = categoryVisuals(line.icon, fallback, semanticColors)
                val lineFormatted = MoneyDisplayFormatter.format(line.amount)
                add(
                    FieldRow(
                        label = TransactionDetailLabels.archivableValue(line.categoryName, line.isArchived),
                        value = "${lineFormatted.sign.glyph}${lineFormatted.symbol} ${lineFormatted.amount}",
                        leading = { BiyuyoIcon(icon = visuals.icon, contentDescription = null, tint = visuals.tint) },
                        trailing = {
                            BasicText(
                                text = TransactionDetailLabels.splitPercentage(line, detail.amount),
                                style = BiyuyoTheme.typography.caption,
                            )
                        },
                    ),
                )
            }
            TransactionCategorization.Uncategorized -> Unit
        }

        detail.payee?.trim()?.takeIf { it.isNotBlank() }?.let { payee ->
            add(FieldRow(label = TransactionDetailLabels.PAYEE_LABEL, value = payee))
        }
        detail.note?.trim()?.takeIf { it.isNotBlank() }?.let { note ->
            add(FieldRow(label = TransactionDetailLabels.NOTE_LABEL, value = note))
        }
        add(FieldRow(label = TransactionDetailLabels.DATE_LABEL, value = TransactionDetailLabels.formatDate(detail.occurredAt)))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shape, SurfaceRole.Card))
            .padding(spacing.md),
    ) {
        rows.forEachIndexed { index, row ->
            DetailRow(
                label = row.label,
                value = row.value,
                leading = row.leading,
                trailing = row.trailing,
                showDivider = index != rows.lastIndex,
            )
        }
    }
}

@Composable
private fun TransactionDetailTagsRow(tags: List<String>, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BiyuyoIcon(icon = PhosphorIcons.Regular.Tag, contentDescription = TransactionDetailLabels.TAGS_LABEL, tint = colors.onSurfaceVariant)
        tags.forEach { tag ->
            // Inert display pill — the same `selected = true, onClick = {}` non-interactive use
            // `DashboardScreen`'s own month chip already establishes; there is no tag-editing
            // affordance on a read-only detail screen (design "minus the add-affordance" note).
            Chip(label = tag, selected = false, onClick = {})
        }
    }
}

/**
 * The debt/reconciliation card (design "Resolved screen layout" step 5) — only rendered by
 * [TransactionDetailPopulatedState] when [TransactionDetail.debtInfo] is present or
 * [TransactionDetail.reconciliationStatus] is not [ReconciliationStatus.UNRECONCILED].
 */
@Composable
private fun TransactionDetailStatusCard(
    detail: TransactionDetail,
    onToggleDebtSettled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalSurfaceStyle.current
    val shape = BiyuyoTheme.shapes.card
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val semanticColors = BiyuyoTheme.semanticColors
    val neutralColors = SemanticColors(fg = colors.onSurfaceVariant, bg = colors.surfaceVariant)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shape, SurfaceRole.Card))
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        val debtInfo = detail.debtInfo
        if (debtInfo != null) {
            TransactionDetailDebtRow(debtInfo = debtInfo, semanticColors = semanticColors, neutralColors = neutralColors)
            if (detail.archivedAt == null) {
                TonalButton(
                    label = if (debtInfo.status == DebtStatus.OPEN) "Marcar como saldada" else "Reabrir deuda",
                    onClick = onToggleDebtSettled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (detail.reconciliationStatus != ReconciliationStatus.UNRECONCILED) {
            StatusBadge(
                text = TransactionsListLabels.reconciliationLabel(detail.reconciliationStatus),
                colors = neutralColors,
            )
        }
    }
}

@Composable
private fun TransactionDetailDebtRow(
    debtInfo: DebtInfo,
    semanticColors: BiyuyoSemanticColors,
    neutralColors: SemanticColors,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val debtColors = when {
        debtInfo.status == DebtStatus.SETTLED -> neutralColors
        debtInfo.direction == DebtDirection.OWE -> semanticColors.expense
        else -> semanticColors.income
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = TransactionDetailLabels.debtDirectionLabel(debtInfo.direction),
                style = typography.caption.copy(color = colors.onSurface3),
            )
            BasicText(
                text = debtInfo.counterpartyName,
                style = typography.body.copy(color = colors.onSurface),
            )
        }
        StatusBadge(text = TransactionDetailLabels.debtStatusLabel(debtInfo.status), colors = debtColors)
    }
}
