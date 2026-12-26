package com.nomoney.feature.ledger

import com.nomoney.ui.loading.MatrixLoading
import com.nomoney.ui.loading.rememberMatrixArrival
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.FunnelX
import com.adamglin.phosphoricons.regular.ListBullets
import com.adamglin.phosphoricons.regular.Wallet
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.color.NoMoneySemanticColors
import com.nomoney.designsystem.color.SemanticColors
import com.nomoney.designsystem.color.entitySwatchFor
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.dimension.emptyStateIconSize
import com.nomoney.designsystem.icon.entityIconFor
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.reporting.domain.TransactionListItem
import com.nomoney.reporting.domain.TransactionAccount
import com.nomoney.ui.badge.StatusBadge
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.chip.PixelActionChip
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.field.NoMoneyTextField
import com.nomoney.ui.icon.NoMoneyIcon
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private enum class MovementsViewMode { LIST, CALENDAR }

private val movementsRatioMode = DecimalMode(decimalPrecision = 8, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
private val movementsHeatmapDotSize = 36.dp

/** Limits the floating menu so long account lists remain scrollable. */
private val accountMenuMaxHeight = 240.dp
/** Gives account names room within a narrow viewport. */
private val accountMenuMinWidth = 220.dp
/** Keeps each menu choice comfortably tappable. */
private val accountMenuRowMinHeight = 48.dp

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
    onAccountSelected: (String?) -> Unit = {},
    onAccountIdToggled: (String) -> Unit = {},
    onClearAccounts: () -> Unit = {},
    onClearFilters: () -> Unit = { onQueryChange("") },
    onAddEntry: () -> Unit = {},
    onEntryClick: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    var viewMode by rememberSaveable { mutableStateOf(MovementsViewMode.LIST) }
    val loadingArrival = rememberMatrixArrival(state == TransactionsListUiState.Loading)

    Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        if (onBack != null) {
            TransactionsListTopBar(
                onBack = onBack,
                viewMode = viewMode,
                onToggleViewMode = {
                    viewMode = if (viewMode == MovementsViewMode.LIST) {
                        MovementsViewMode.CALENDAR
                    } else {
                        MovementsViewMode.LIST
                    }
                },
            )
        }
        when (state) {
            TransactionsListUiState.Loading -> MatrixLoading("Cargando movimientos", Modifier.weight(1f).fillMaxSize())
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
                selectedAccountIds = state.selectedAccountIds,
                accountOptions = state.accountOptions,
                viewMode = viewMode,
                onQueryChange = onQueryChange,
                onDebtFilterChange = onDebtFilterChange,
                onTagSelected = onTagSelected,
                onAccountIdToggled = onAccountIdToggled,
                onClearAccounts = onClearAccounts,
                onClearFilters = onClearFilters,
                onEntryClick = onEntryClick,
                modifier = Modifier.weight(1f).then(loadingArrival),
            )
            is TransactionsListUiState.EmptySearch -> TransactionsListSearchableState(
                state = state,
                query = state.query,
                debtFilter = state.debtFilter,
                selectedTag = state.selectedTag,
                availableTags = state.availableTags,
                selectedAccountIds = state.selectedAccountIds,
                accountOptions = state.accountOptions,
                viewMode = viewMode,
                onQueryChange = onQueryChange,
                onDebtFilterChange = onDebtFilterChange,
                onTagSelected = onTagSelected,
                onAccountIdToggled = onAccountIdToggled,
                onClearAccounts = onClearAccounts,
                onClearFilters = onClearFilters,
                onEntryClick = onEntryClick,
                modifier = Modifier.weight(1f).then(loadingArrival),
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
private fun TransactionsListTopBar(
    onBack: () -> Unit,
    viewMode: MovementsViewMode,
    onToggleViewMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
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
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = TransactionsListLabels.BACK_CONTENT_DESCRIPTION,
                    tint = colors.onSurface,
                    size = 16.dp,
                )
            }
            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
            BasicText(
                text = TransactionsListLabels.TITLE.uppercase(),
                style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
            )
        }

        // List <-> Calendar view toggle (Nothing hardware pill)
        Row(
            modifier = Modifier
                .clip(NoMoneyTheme.shapes.pill)
                .background(colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                .clickable(onClick = onToggleViewMode)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isList = viewMode == MovementsViewMode.LIST
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isList) colors.primary else colors.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.ListBullets,
                    contentDescription = "Vista lista",
                    tint = if (isList) onColorFor(colors.primary) else colors.onSurfaceVariant,
                    size = 15.dp,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (!isList) colors.primary else colors.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CalendarBlank,
                    contentDescription = "Vista calendario",
                    tint = if (!isList) onColorFor(colors.primary) else colors.onSurfaceVariant,
                    size = 15.dp,
                )
            }
        }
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
    selectedAccountIds: Set<String>,
    accountOptions: List<TransactionAccount>,
    viewMode: MovementsViewMode,
    onQueryChange: (String) -> Unit,
    onDebtFilterChange: (DebtFilter) -> Unit,
    onTagSelected: (String?) -> Unit,
    onAccountIdToggled: (String) -> Unit,
    onClearAccounts: () -> Unit,
    onClearFilters: () -> Unit,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motionStandard = NoMoneyTheme.motion.standard
    val motionEnter = NoMoneyTheme.motion.enter
    val motionExit = NoMoneyTheme.motion.exit

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        NoMoneyTextField(
            value = query,
            onValueChange = onQueryChange,
            label = TransactionsListLabels.SEARCH_LABEL,
            placeholder = TransactionsListLabels.SEARCH_PLACEHOLDER,
        )

        // Borderless Nothing filter tabs with Signal Red active dot underneath
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                DebtFilter.ALL to "TODOS",
                DebtFilter.ONLY_DEBT to "DEUDAS",
                DebtFilter.EXCLUDE_DEBT to "SIN DEUDAS",
            ).forEach { (filter, label) ->
                val selected = debtFilter == filter
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onDebtFilterChange(filter) },
                        )
                        .padding(vertical = spacing.xs),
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
            availableTags.forEach { tag ->
                val selected = selectedTag == tag
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTagSelected(tag) },
                        )
                        .padding(vertical = spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    BasicText(
                        text = "#${tag.uppercase()}",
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

        if (accountOptions.isNotEmpty() || selectedAccountIds.isNotEmpty()) {
            AccountFilterMenu(accountOptions, selectedAccountIds, onAccountIdToggled, onClearAccounts)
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
                is TransactionsListUiState.Populated -> TransactionsMonthlyContent(
                    sections = animatedState.sections,
                    viewMode = viewMode,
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

/** The kit has no anchored multi-select menu; its chip and theme surface provide the chrome. */
@Composable
private fun AccountFilterMenu(
    accounts: List<TransactionAccount>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var anchorHeight by remember { mutableIntStateOf(0) }
    val spacing = NoMoneyTheme.spacing
    val style = LocalSurfaceStyle.current
    val duplicateNames = accounts.groupingBy { it.name }.eachCount()
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    val motion = NoMoneyTheme.motion

    Box(Modifier.onSizeChanged { anchorHeight = it.height }) {
        PixelActionChip(
            label = if (selectedIds.isEmpty()) "TODOS LOS BANCOS ▾" else "BANCOS: ${selectedIds.size} ▾",
            highlighted = selectedIds.isNotEmpty(),
            onClick = { expanded = !expanded },
            modifier = Modifier.semantics { stateDescription = if (expanded) "Expandido" else "Contraído" },
        )
        if (visibility.currentState || visibility.targetState) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorHeight),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(
                    visibleState = visibility,
                    enter = fadeIn(tween(motion.quick, easing = motion.enter)),
                    exit = fadeOut(tween(motion.quick, easing = motion.exit)),
                ) {
                    Column(
                        modifier = Modifier.widthIn(min = accountMenuMinWidth).heightIn(max = accountMenuMaxHeight)
                            .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Modal))
                            .verticalScroll(rememberScrollState()).padding(spacing.sm),
                    ) {
                        AccountFilterOption("Todos los bancos", selectedIds.isEmpty(), onClear)
                        accounts.forEachIndexed { index, account ->
                            NothingDottedHorizontalDivider(modifier = Modifier.padding(horizontal = spacing.sm))
                            val number = accounts.take(index + 1).count { it.name == account.name }
                            val label = if ((duplicateNames[account.name] ?: 0) > 1) "${account.name} ($number)" else account.name
                            AccountFilterOption(label, account.id in selectedIds) { onToggle(account.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountFilterOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = accountMenuRowMinHeight)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(if (selected) colors.primary else colors.surface3, CircleShape),
        )
        BasicText(
            text = label,
            modifier = Modifier.weight(1f),
            style = (if (selected) typography.bodyStrong else typography.body).copy(
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            ),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(motion.quick, easing = motion.enter)),
            exit = fadeOut(tween(motion.quick, easing = motion.exit)),
        ) {
            NoMoneyIcon(PhosphorIcons.Regular.Check, contentDescription = null, tint = colors.primary, size = 16.dp)
        }
    }
}

@Composable
private fun TransactionsListEmptyNoDataState(onAddEntry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoMoneyIcon(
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
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoMoneyIcon(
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
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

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
 * Monthly-partitioned movements view:
 * - Month navigator (`◀ MES AÑO ▶`)
 * - Monthly Income | Expense instrument card (per-currency honest totals)
 * - In [MovementsViewMode.LIST]: date-grouped dotted-hairline cards for the selected month
 * - In [MovementsViewMode.CALENDAR]: 5-step Signal Red spending heatmap (matching Reports)
 *   where tapping a day filters the list below to that day's movements.
 */
@Composable
private fun TransactionsMonthlyContent(
    sections: List<TransactionSection>,
    viewMode: MovementsViewMode,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    val tz = remember { TimeZone.currentSystemDefault() }
    val today = remember { Clock.System.todayIn(tz) }
    val allItems = remember(sections) { sections.flatMap { it.items } }

    // Default to the latest transaction's month (or current month if none)
    val initialDate = remember(allItems) {
        allItems.firstOrNull()?.occurredAt?.toLocalDateTime(tz)?.date ?: today
    }
    var selectedYear by rememberSaveable(initialDate.year) { mutableIntStateOf(initialDate.year) }
    var selectedMonth by rememberSaveable(initialDate.month.ordinal + 1) {
        mutableIntStateOf(initialDate.month.ordinal + 1)
    }
    var selectedCalendarDay by rememberSaveable(selectedYear, selectedMonth) { mutableStateOf<Int?>(null) }

    val monthItems = remember(allItems, selectedYear, selectedMonth) {
        allItems.filter { item ->
            val d = item.occurredAt.toLocalDateTime(tz).date
            d.year == selectedYear && (d.month.ordinal + 1) == selectedMonth
        }
    }

    // Per-currency monthly income & expense totals (never mixing currencies)
    val monthlyIncomeByCurrency = remember(monthItems) {
        monthItems
            .filter { it.entryType == EntryType.INCOME }
            .groupBy { it.amount.currency }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount.amount.abs() } }
            .entries
            .sortedByDescending { it.value }
    }
    val monthlyExpenseByCurrency = remember(monthItems) {
        monthItems
            .filter { it.entryType == EntryType.EXPENSE }
            .groupBy { it.amount.currency }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount.amount.abs() } }
            .entries
            .sortedByDescending { it.value }
    }

    val visibleItems = remember(monthItems, viewMode, selectedCalendarDay) {
        if (viewMode == MovementsViewMode.CALENDAR && selectedCalendarDay != null) {
            monthItems.filter { item ->
                item.occurredAt.toLocalDateTime(tz).date.day == selectedCalendarDay
            }
        } else {
            monthItems
        }
    }
    val visibleSections = remember(visibleItems) {
        groupIntoSections(visibleItems, tz, today)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = dockClearance + spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.xxl),
    ) {
        // 1. Month navigator + Monthly Income/Expense summary
        item(key = "month-header-summary") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant, CircleShape)
                            .clickable {
                                if (selectedMonth == 1) {
                                    selectedYear -= 1
                                    selectedMonth = 12
                                } else {
                                    selectedMonth -= 1
                                }
                                selectedCalendarDay = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretLeft,
                            contentDescription = "Mes anterior",
                            tint = colors.onSurface,
                            size = 15.dp,
                        )
                    }

                    BasicText(
                        text = "${monthNameEs(selectedMonth)} $selectedYear",
                        style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                    )

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant, CircleShape)
                            .clickable {
                                if (selectedMonth == 12) {
                                    selectedYear += 1
                                    selectedMonth = 1
                                } else {
                                    selectedMonth += 1
                                }
                                selectedCalendarDay = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretRight,
                            contentDescription = "Mes siguiente",
                            tint = colors.onSurface,
                            size = 15.dp,
                        )
                    }
                }

                // Flat Monthly Income | Expense strip directly on dot-matrix canvas
                Column(modifier = Modifier.fillMaxWidth()) {
                    NothingDottedHorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.lg)
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonthlyFlowColumn(
                            label = "INGRESOS DEL MES",
                            entries = monthlyIncomeByCurrency,
                            prefix = "+",
                            accentColor = semanticColors.income.fg,
                            modifier = Modifier.weight(1f),
                        )
                        NothingDottedVerticalDivider(
                            modifier = Modifier
                                .padding(horizontal = spacing.md)
                                .fillMaxHeight(),
                        )
                        MonthlyFlowColumn(
                            label = "EGRESOS DEL MES",
                            entries = monthlyExpenseByCurrency,
                            prefix = "−",
                            accentColor = semanticColors.expense.fg,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    NothingDottedHorizontalDivider()
                }
            }
        }

        // 2. Calendar Heatmap card (when in CALENDAR mode)
        if (viewMode == MovementsViewMode.CALENDAR) {
            item(key = "calendar-heatmap") {
                MovementsCalendarHeatmapCard(
                    year = selectedYear,
                    month = selectedMonth,
                    monthItems = monthItems,
                    selectedDay = selectedCalendarDay,
                    timeZone = tz,
                    onSelectDay = { day ->
                        selectedCalendarDay = if (selectedCalendarDay == day) null else day
                    },
                )
            }
        }

        // 3. Date-grouped movements for the selected month (or selected calendar day)
        if (visibleSections.isEmpty()) {
            item(key = "empty-month") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
                        .padding(spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = if (selectedCalendarDay != null) {
                            "Sin movimientos el día $selectedCalendarDay"
                        } else {
                            "Sin movimientos en ${monthNameEs(selectedMonth).lowercase()} $selectedYear"
                        },
                        style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
                    )
                }
            }
        } else {
            visibleSections.forEachIndexed { index, section ->
                item(key = "section-${selectedYear}-${selectedMonth}-${selectedCalendarDay}-$index") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index > 0) spacing.sm else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        DateSectionHeader(label = section.label)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            NothingDottedHorizontalDivider()
                            section.items.forEachIndexed { rowIdx, item ->
                                if (rowIdx > 0) NothingDottedHorizontalDivider()
                                TransactionsListEntryRow(
                                    item = item,
                                    semanticColors = semanticColors,
                                    onEntryClick = onEntryClick,
                                )
                            }
                            NothingDottedHorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyFlowColumn(
    label: String,
    entries: List<Map.Entry<CurrencyCode, BigDecimal>>,
    prefix: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BasicText(
            text = label,
            style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurfaceVariant),
            maxLines = 1,
        )
        val primary = entries.firstOrNull()
        if (primary == null) {
            BasicText(
                text = "${prefix}0.00",
                style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface3),
                maxLines = 1,
            )
        } else {
            val fmt = MoneyDisplayFormatter.format(Money(primary.value, primary.key))
            BasicText(
                text = "$prefix${fmt.symbol} ${fmt.amount}",
                style = typography.display.copy(fontSize = 18.sp, color = accentColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            entries.drop(1).take(1).forEach { secondary ->
                val secFmt = MoneyDisplayFormatter.format(Money(secondary.value, secondary.key))
                BasicText(
                    text = "$prefix${secFmt.symbol} ${secFmt.amount}",
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MovementsCalendarHeatmapCard(
    year: Int,
    month: Int,
    monthItems: List<TransactionListItem>,
    selectedDay: Int?,
    timeZone: TimeZone,
    onSelectDay: (Int) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    val firstOfMonth = LocalDate(year, month, 1)
    val daysInMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    val leadingEmptyDays = firstOfMonth.dayOfWeek.ordinal // Mon=0 .. Sun=6

    // Determine primary expense currency for intensity weight (or fallback to count if mixed)
    val expenseItems = remember(monthItems) { monthItems.filter { it.entryType == EntryType.EXPENSE } }
    val primaryCurrency = remember(expenseItems) {
        expenseItems.groupBy { it.amount.currency }.maxByOrNull { it.value.size }?.key
    }
    val dailyTotals = remember(expenseItems, primaryCurrency) {
        val map = mutableMapOf<Int, BigDecimal>()
        for (item in expenseItems) {
            val day = item.occurredAt.toLocalDateTime(timeZone).date.day
            val add = if (primaryCurrency == null || item.amount.currency == primaryCurrency) {
                item.amount.amount.abs()
            } else {
                BigDecimal.ZERO
            }
            map[day] = (map[day] ?: BigDecimal.ZERO) + add
        }
        map
    }
    val maxDaySpent = remember(dailyTotals) {
        dailyTotals.values.maxOrNull() ?: BigDecimal.ZERO
    }

    val heatBase = colors.primary
    val heatLevels = listOf(
        colors.surfaceVariant,
        heatBase.copy(alpha = 0.22f),
        heatBase.copy(alpha = 0.48f),
        heatBase.copy(alpha = 0.74f),
        heatBase,
    )
    val weekHeaders = listOf("L", "M", "X", "J", "V", "S", "D")
    val cells: List<Int?> = List(leadingEmptyDays) { null } + (1..daysInMonth).toList()
    val rows = cells.chunked(7)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shapes.card, SurfaceRole.Card))
            .padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "GASTO POR DÍA",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            BasicText(
                text = primaryCurrency?.value ?: "MES",
                style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurface3),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            weekHeaders.forEach { header ->
                Box(
                    modifier = Modifier.size(movementsHeatmapDotSize),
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
                        val day = week.getOrNull(col)
                        if (day == null) {
                            Spacer(modifier = Modifier.size(movementsHeatmapDotSize))
                        } else {
                            val spent = dailyTotals[day] ?: BigDecimal.ZERO
                            val level = when {
                                spent <= BigDecimal.ZERO || maxDaySpent <= BigDecimal.ZERO -> 0
                                else -> {
                                    val ratio = spent.divide(maxDaySpent, movementsRatioMode).floatValue(exactRequired = false)
                                    when {
                                        ratio <= 0.25f -> 1
                                        ratio <= 0.50f -> 2
                                        ratio <= 0.75f -> 3
                                        else -> 4
                                    }
                                }
                            }
                            val isSelected = selectedDay == day
                            val bg = heatLevels[level]
                            val fg = when {
                                level >= 3 -> onColorFor(heatBase)
                                level >= 1 -> colors.onSurface
                                else -> colors.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .size(movementsHeatmapDotSize)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.5.dp, colors.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectDay(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = day.toString(),
                                    style = typography.caption.copy(fontSize = 11.sp, color = fg),
                                )
                            }
                        }
                    }
                }
            }
        }

        NothingDottedHorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedDay != null) {
                val spent = dailyTotals[selectedDay] ?: BigDecimal.ZERO
                val readout = if (primaryCurrency != null && spent > BigDecimal.ZERO) {
                    val fmt = MoneyDisplayFormatter.format(Money(spent, primaryCurrency))
                    "DÍA $selectedDay · −${fmt.symbol} ${fmt.amount}"
                } else {
                    "DÍA $selectedDay · SIN GASTOS"
                }
                BasicText(
                    text = readout,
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

private fun monthNameEs(month: Int): String = when (month) {
    1 -> "ENERO"
    2 -> "FEBRERO"
    3 -> "MARZO"
    4 -> "ABRIL"
    5 -> "MAYO"
    6 -> "JUNIO"
    7 -> "JULIO"
    8 -> "AGOSTO"
    9 -> "SEPTIEMBRE"
    10 -> "OCTUBRE"
    11 -> "NOVIEMBRE"
    12 -> "DICIEMBRE"
    else -> ""
}

/**
 * One date bucket's header (design R5) — `internal` to this screen since no second consumer
 * exists yet (component-reuse rule: a single-consumer element stays local until it does).
 */
@Composable
private fun DateSectionHeader(label: String, modifier: Modifier = Modifier) {
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

    BasicText(
        text = label.uppercase(),
        modifier = modifier.padding(horizontal = spacing.xs),
        style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
    )
}

@Composable
private fun TransactionsListEntryRow(
    item: TransactionListItem,
    semanticColors: NoMoneySemanticColors,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val visuals = entryVisuals(item.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(item.amount)
    val hasBadges = item.tagCount > 0 ||
        item.debtInfo != null ||
        item.reconciliationStatus != ReconciliationStatus.UNRECONCILED

    val rowIcon = if (item.categoryIcon != null) entityIconFor(item.categoryIcon) else visuals.icon
    val rowIconTint = item.categoryColor?.let(::entitySwatchFor)?.swatch ?: visuals.tint

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(transactionsListEntryRowTestTag)
            .clickable { onEntryClick(item.id) }
            .padding(vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        NoMoneyIcon(
            icon = rowIcon,
            contentDescription = null,
            tint = rowIconTint,
            size = 18.dp,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BasicText(
                text = item.payee?.trim()?.takeIf { it.isNotBlank() } ?: DashboardLabels.MOVEMENT_FALLBACK_TITLE,
                style = typography.bodyStrong.copy(color = colors.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = TransactionsListLabels.subtitle(item.subtitle),
                style = typography.caption.copy(color = colors.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hasBadges) {
                TransactionsListBadges(item = item, semanticColors = semanticColors)
            }
        }

        BasicText(
            text = "${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}",
            style = typography.bodyStrong.copy(
                fontSize = 14.sp,
                color = visuals.tint,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Composes [StatusBadge]s for one row's tags/debt/reconciliation (spec R4) — no new badge
 * primitive, per `nomoney-component-reuse`.
 *
 * None of the three roles map cleanly onto [NoMoneySemanticColors]' income/expense/transfer/
 * adjustment/destructive set (they are status pills, not entry-type indicators), so the tag-count
 * and reconciliation pills use the theme's own neutral surface/on-surface pair rather than
 * inventing a new color token, and the debt pill borrows expense/income only for its OPEN
 * direction (an unsettled debt still reads as money owed/owing) — a settled debt falls back to
 * the same neutral pair, since it no longer represents an open flow.
 */
@Composable
private fun TransactionsListBadges(
    item: TransactionListItem,
    semanticColors: NoMoneySemanticColors,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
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
