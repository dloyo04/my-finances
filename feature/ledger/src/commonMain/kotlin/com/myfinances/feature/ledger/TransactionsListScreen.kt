package com.myfinances.feature.ledger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.FunnelX
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.color.SemanticColors
import com.myfinances.designsystem.dimension.dockClearance
import com.myfinances.designsystem.dimension.emptyStateIconSize
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.reporting.domain.TransactionListItem
import com.myfinances.ui.badge.StatusBadge
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.entry.EntryRow
import com.myfinances.ui.field.BiyuyoTextField
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * Applied to each row, so [TransactionsListScreenBehaviorTest] can count the rendered rows
 * without depending on their content — same shape as [dashboardEntryRowTestTag].
 */
internal const val transactionsListEntryRowTestTag = "TransactionsListEntryRow"

/**
 * The TransactionsList screen. Dumb — a pure function of [state] and its callbacks, with no
 * ViewModel or Koin lookup inside it (the container half is [TransactionsListRoute]), mirroring
 * [DashboardScreen] file-for-file (design's "mirrors Dashboard" technical approach).
 *
 * [onAddEntry] defaults to a no-op, same inert-CTA pattern [DashboardScreen.onAddEntry] already
 * uses — the add-entry destination does not exist yet (spec R7).
 *
 * [onBack] defaults to `null`, which renders no top bar at all — this screen works both as a tab
 * (no back affordance, matching every other dock destination) and as a destination pushed on top
 * of Dashboard's own "Ver todos" tap, where a non-null [onBack] adds the same back-arrow top bar
 * `TransactionDetailScreen` already uses.
 */
@Composable
fun TransactionsListScreen(
    state: TransactionsListUiState,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onDebtFilterChange: (DebtFilter) -> Unit = {},
    onTagSelected: (String?) -> Unit = {},
    onClearFilters: () -> Unit = { onQueryChange("") },
    onAddEntry: () -> Unit = {},
    onEntryClick: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        if (onBack != null) {
            TransactionsListTopBar(onBack = onBack)
        }
        when (state) {
            TransactionsListUiState.Loading -> Box(modifier = Modifier.weight(1f).fillMaxSize())
            TransactionsListUiState.EmptyNoData -> TransactionsListEmptyNoDataState(
                onAddEntry = onAddEntry,
                modifier = Modifier.weight(1f),
            )
            TransactionsListUiState.Failed -> TransactionsListFailedState(onRetry = onRetry, modifier = Modifier.weight(1f))
            is TransactionsListUiState.Populated -> TransactionsListSearchableState(
                state = state,
                query = state.query,
                debtFilter = state.debtFilter,
                selectedTag = state.selectedTag,
                availableTags = state.availableTags,
                onQueryChange = onQueryChange,
                onDebtFilterChange = onDebtFilterChange,
                onTagSelected = onTagSelected,
                onClearFilters = onClearFilters,
                onEntryClick = onEntryClick,
                modifier = Modifier.weight(1f),
            )
            is TransactionsListUiState.EmptySearch -> TransactionsListSearchableState(
                state = state,
                query = state.query,
                debtFilter = state.debtFilter,
                selectedTag = state.selectedTag,
                availableTags = state.availableTags,
                onQueryChange = onQueryChange,
                onDebtFilterChange = onDebtFilterChange,
                onTagSelected = onTagSelected,
                onClearFilters = onClearFilters,
                onEntryClick = onEntryClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * The back-arrow top bar shown only when [TransactionsListScreen] is pushed rather than a tab —
 * same shape as `TransactionDetailScreen`'s own private top bar, without the edit/archived
 * affordances that screen alone needs.
 */
@Composable
private fun TransactionsListTopBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth().padding(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.ArrowLeft,
            contentDescription = TransactionsListLabels.BACK_CONTENT_DESCRIPTION,
            tint = colors.onSurface,
            modifier = Modifier.clickable(onClick = onBack),
        )
        BasicText(
            text = TransactionsListLabels.TITLE,
            style = typography.title.copy(color = colors.onSurface),
        )
    }
}

/**
 * The search box plus its content area, shared by [TransactionsListUiState.Populated] and
 * [TransactionsListUiState.EmptySearch] — both states carry a query the user can keep editing
 * (design D5), so the field itself never disappears while search is meaningfully in play.
 *
 * [state] is only ever a [TransactionsListUiState.Populated] or [TransactionsListUiState.EmptySearch]
 * (enforced by the two call sites in [TransactionsListScreen]); it stays typed as the sealed
 * interface so the `when` inside the [AnimatedContent] content lambda reads naturally.
 */
@Composable
private fun TransactionsListSearchableState(
    state: TransactionsListUiState,
    query: String,
    debtFilter: DebtFilter,
    selectedTag: String?,
    availableTags: List<String>,
    onQueryChange: (String) -> Unit,
    onDebtFilterChange: (DebtFilter) -> Unit,
    onTagSelected: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val motionStandard = BiyuyoTheme.motion.standard
    val motionEnter = BiyuyoTheme.motion.enter
    val motionExit = BiyuyoTheme.motion.exit

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BiyuyoTextField(
            value = query,
            onValueChange = onQueryChange,
            label = TransactionsListLabels.SEARCH_LABEL,
            placeholder = TransactionsListLabels.SEARCH_PLACEHOLDER,
        )

        // Debt mode + Tag filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            listOf(
                DebtFilter.ALL to "Todos",
                DebtFilter.ONLY_DEBT to "Solo deudas",
                DebtFilter.EXCLUDE_DEBT to "Sin deudas",
            ).forEach { (filter, label) ->
                val selected = debtFilter == filter
                Row(
                    modifier = Modifier
                        .clip(BiyuyoTheme.shapes.pill)
                        .background(if (selected) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.pill)
                        .clickable { onDebtFilterChange(filter) }
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Box(modifier = Modifier.size(5.dp).background(colors.primary, CircleShape))
                    }
                    BasicText(
                        text = label,
                        style = typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
                    )
                }
            }
            availableTags.forEach { tag ->
                val selected = selectedTag == tag
                Row(
                    modifier = Modifier
                        .clip(BiyuyoTheme.shapes.pill)
                        .background(if (selected) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.pill)
                        .clickable { onTagSelected(tag) }
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Box(modifier = Modifier.size(5.dp).background(colors.primary, CircleShape))
                    }
                    BasicText(
                        text = "#$tag",
                        style = typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = state,
            contentKey = { it is TransactionsListUiState.Populated },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "transactionsListContent",
            transitionSpec = {
                fadeIn(tween(motionStandard, easing = motionEnter))
                    .togetherWith(fadeOut(tween(motionStandard, easing = motionExit)))
            },
        ) { animatedState ->
            when (animatedState) {
                is TransactionsListUiState.Populated -> TransactionsListSections(
                    sections = animatedState.sections,
                    onEntryClick = onEntryClick,
                )
                is TransactionsListUiState.EmptySearch -> TransactionsListEmptySearchState(
                    onClearFilters = onClearFilters,
                )
                else -> Unit
            }
        }
    }
}

@Composable
private fun TransactionsListEmptyNoDataState(onAddEntry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.Wallet,
            contentDescription = null,
            tint = colors.primary,
            size = emptyStateIconSize,
        )
        BasicText(
            text = TransactionsListLabels.EMPTY_NO_DATA_TITLE,
            style = typography.headline.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        FilledButton(label = TransactionsListLabels.EMPTY_NO_DATA_CTA, onClick = onAddEntry)
    }
}

@Composable
private fun TransactionsListEmptySearchState(onClearFilters: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.FunnelX,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            size = emptyStateIconSize,
        )
        BasicText(
            text = TransactionsListLabels.EMPTY_SEARCH_TITLE,
            style = typography.headline.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        FilledButton(label = TransactionsListLabels.EMPTY_SEARCH_CTA, onClick = onClearFilters)
    }
}

@Composable
private fun TransactionsListFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = TransactionsListLabels.FAILED_TITLE,
            style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = TransactionsListLabels.FAILED_MESSAGE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.RETRY, onClick = onRetry)
    }
}

/**
 * The date-grouped, scrollable row list (R5). A [LazyColumn] rather than a scrolling [Column]
 * (unlike [DashboardScreen]'s bounded 5-row list) — the whole ledger's history has no upper
 * bound, so eagerly composing every row would not scale the way Dashboard's capped recent list does.
 */
@Composable
private fun TransactionsListSections(
    sections: List<TransactionSection>,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semanticColors = BiyuyoTheme.semanticColors
    val spacing = BiyuyoTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = dockClearance + spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        sections.forEachIndexed { index, section ->
            item(key = "header-$index") {
                DateSectionHeader(label = section.label)
            }
            items(section.items, key = { it.id }) { item ->
                TransactionsListEntryRow(item = item, semanticColors = semanticColors, onEntryClick = onEntryClick)
            }
        }
    }
}

/**
 * One date bucket's header (design R5) — `internal` to this screen since no second consumer
 * exists yet (component-reuse rule: a single-consumer element stays local until it does).
 */
@Composable
private fun DateSectionHeader(label: String, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    BasicText(
        text = label,
        modifier = modifier.padding(vertical = spacing.xs),
        style = typography.caption.copy(color = colors.onSurfaceVariant),
    )
}

@Composable
private fun TransactionsListEntryRow(
    item: TransactionListItem,
    semanticColors: BiyuyoSemanticColors,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visuals = entryVisuals(item.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(item.amount)
    val hasBadges = item.tagCount > 0 ||
        item.debtInfo != null ||
        item.reconciliationStatus != ReconciliationStatus.UNRECONCILED

    EntryRow(
        icon = { BiyuyoIcon(icon = visuals.icon, contentDescription = null, tint = visuals.tint) },
        iconContainerColor = visuals.containerColor,
        title = item.payee?.trim()?.takeIf { it.isNotBlank() } ?: DashboardLabels.MOVEMENT_FALLBACK_TITLE,
        subtitle = TransactionsListLabels.subtitle(item.subtitle),
        amount = "${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}",
        amountColor = visuals.tint,
        badges = if (hasBadges) {
            { TransactionsListBadges(item = item, semanticColors = semanticColors) }
        } else {
            null
        },
        onClick = { onEntryClick(item.id) },
        modifier = modifier.testTag(transactionsListEntryRowTestTag),
    )
}

/**
 * Composes [StatusBadge]s for one row's tags/debt/reconciliation (spec R4) — no new badge
 * primitive, per `biyuyo-component-reuse`.
 *
 * None of the three roles map cleanly onto [BiyuyoSemanticColors]' income/expense/transfer/
 * adjustment/destructive set (they are status pills, not entry-type indicators), so the tag-count
 * and reconciliation pills use the theme's own neutral surface/on-surface pair rather than
 * inventing a new color token, and the debt pill borrows expense/income only for its OPEN
 * direction (an unsettled debt still reads as money owed/owing) — a settled debt falls back to
 * the same neutral pair, since it no longer represents an open flow.
 */
@Composable
private fun TransactionsListBadges(
    item: TransactionListItem,
    semanticColors: BiyuyoSemanticColors,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val neutralColors = SemanticColors(fg = colors.onSurfaceVariant, bg = colors.surfaceVariant)

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
        if (item.tagCount > 0) {
            StatusBadge(text = TransactionsListLabels.tagCountLabel(item.tagCount), colors = neutralColors)
        }
        val debtInfo = item.debtInfo
        if (debtInfo != null) {
            val debtColors = when {
                debtInfo.status == DebtStatus.SETTLED -> neutralColors
                debtInfo.direction == DebtDirection.OWE -> semanticColors.expense
                else -> semanticColors.income
            }
            StatusBadge(text = TransactionsListLabels.debtLabel(debtInfo), colors = debtColors)
        }
        if (item.reconciliationStatus != ReconciliationStatus.UNRECONCILED) {
            StatusBadge(text = TransactionsListLabels.reconciliationLabel(item.reconciliationStatus), colors = neutralColors)
        }
    }
}
