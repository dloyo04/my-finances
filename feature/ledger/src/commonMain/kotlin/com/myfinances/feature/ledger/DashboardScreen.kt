package com.myfinances.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Wallet
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.reporting.domain.CategoryShare
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.RecentEntry
import com.myfinances.ui.amount.AmountDisplay
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.chart.DonutChart
import com.myfinances.ui.chart.DonutSlice
import com.myfinances.ui.chip.Chip
import com.myfinances.ui.entry.AccountCard
import com.myfinances.ui.entry.EntryRow
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.progress.ProgressBar

/**
 * Applied to each recent-movements [EntryRow], so [DashboardScreenTest] (and
 * any future test) can count the rendered rows without depending on their
 * content — `internal`, reachable from this module's own test source sets the
 * same way `core/ui`'s `donutLegendRowTestTag` is from `:core:ui`'s.
 */
internal const val dashboardEntryRowTestTag = "DashboardRecentEntryRow"

/** The empty-state placeholder glyph's size. A calibration, not a token — see [DonutChart]'s own `donutSize` for the same reasoning. */
private val emptyStateIconSize = 48.dp

/**
 * The Dashboard home screen. Dumb — a pure function of [state] and the two
 * callbacks, with no ViewModel or Koin lookup inside it (the container half is
 * [DashboardRoute]), same container/presentational split `feature/onboarding`
 * already uses.
 */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onAddEntry: () -> Unit = {},
) {
    when (state) {
        // Not a spinner, matching `androidApp`'s own `StartupState.Loading`
        // convention: the query is one database read, and a spinner that
        // flashes for a few dozen milliseconds is more noticeable than an
        // empty themed surface that becomes the screen.
        DashboardUiState.Loading -> Box(modifier = modifier.fillMaxSize())
        DashboardUiState.Empty -> DashboardEmptyState(onAddEntry = onAddEntry, modifier = modifier)
        is DashboardUiState.Populated -> DashboardPopulatedState(home = state.home, onAddEntry = onAddEntry, modifier = modifier)
        DashboardUiState.Failed -> DashboardFailedState(onRetry = onRetry, modifier = modifier)
    }
}

@Composable
private fun DashboardEmptyState(onAddEntry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // A private placeholder pending the real empty-state mascot (design
        // open question, blocked on D8 assets) — reusing onboarding's own
        // hand-off-card icon CHOICE (a wallet glyph), not its code: a feature
        // module never imports another feature module's composables.
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.Wallet,
            contentDescription = null,
            tint = colors.primary,
            size = emptyStateIconSize,
        )
        BasicText(
            text = DashboardLabels.EMPTY_TITLE,
            style = typography.headline.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = DashboardLabels.EMPTY_SUBTITLE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.EMPTY_CTA, onClick = onAddEntry)
    }
}

@Composable
private fun DashboardFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = DashboardLabels.FAILED_TITLE,
            style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = DashboardLabels.FAILED_MESSAGE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.RETRY, onClick = onRetry)
    }
}

@Composable
private fun DashboardPopulatedState(home: DashboardHome, onAddEntry: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val semanticColors = BiyuyoTheme.semanticColors
    val palette = BiyuyoTheme.categoryPalette

    // Scrollable: hero + accounts row + progress + donut + up to 5 recent
    // rows routinely overflows a phone-height viewport, and a fixed-height
    // clip here is exactly the "interaction that cannot land" Test Integrity
    // warns about — `performScrollTo()` needs a surface that actually scrolls.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        // No icon, no caret: a control promising a dropdown that does not
        // exist yet is a lie (design D-F). Selected, non-interactive.
        Chip(label = DashboardLabels.MONTH_CHIP, selected = true, onClick = {})

        val heroBalance = MoneyDisplayFormatter.format(home.summary.totalBalance)
        AmountDisplay(
            symbol = heroBalance.symbol,
            amount = heroBalance.amount,
            sign = heroBalance.sign.glyph.ifEmpty { null },
        )

        if (home.summary.accountBalances.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                items(home.summary.accountBalances, key = { it.accountId }) { account ->
                    val formatted = MoneyDisplayFormatter.format(account.balance)
                    AccountCard(
                        icon = { BasicText(text = formatted.symbol, style = BiyuyoTheme.typography.body) },
                        label = account.accountName,
                        balance = "${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}",
                    )
                }
            }
        }

        // Two complementary shares of one total ARE fill-over-track (design
        // D-F). `incomeShare == null` (zero flow this period) renders a
        // neutral, undistinguishable bar rather than reading as "all expense".
        //
        // `floatValue(exactRequired = false)` (bignum's own conversion, not a
        // `toStringExpanded()` round-trip) is safe ONLY at this display
        // boundary: `incomeShare` only ever drives `ProgressBar`'s pixel fill
        // fraction here, never a monetary comparison or a persisted value —
        // the `Money`/`BigDecimal` figures it was derived from stay untouched
        // upstream in `:shared:reporting` (`myfinances-money`: rounding is a
        // display-only concern).
        val incomeShare = home.incomeShare
        ProgressBar(
            progress = incomeShare?.floatValue(exactRequired = false) ?: 0f,
            tint = if (incomeShare != null) semanticColors.income.fg else colors.surfaceVariant,
            trackTint = if (incomeShare != null) semanticColors.expense.fg else colors.surfaceVariant,
            style = SolidSurfaceStyle,
        )

        if (home.categoryShares.isNotEmpty()) {
            DonutChart(
                slices = home.categoryShares.mapIndexed { index, share ->
                    share.toDonutSlice(index = index, palette = palette, otrosColor = colors.onSurface3)
                },
            )
        }

        if (home.recentEntries.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                home.recentEntries.forEach { entry ->
                    DashboardEntryRow(entry = entry, semanticColors = semanticColors)
                }
            }
        }

        FilledButton(label = DashboardLabels.ADD_ENTRY_CTA, onClick = onAddEntry)
    }
}

@Composable
private fun DashboardEntryRow(entry: RecentEntry, semanticColors: BiyuyoSemanticColors, modifier: Modifier = Modifier) {
    val visuals = entryVisuals(entry.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(entry.amount)

    EntryRow(
        icon = { BiyuyoIcon(icon = visuals.icon, contentDescription = null, tint = visuals.tint) },
        iconContainerColor = visuals.containerColor,
        title = entry.payee?.trim()?.takeIf { it.isNotBlank() } ?: DashboardLabels.MOVEMENT_FALLBACK_TITLE,
        subtitle = visuals.subtitle,
        amount = "${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}",
        amountColor = visuals.tint,
        modifier = modifier.testTag(dashboardEntryRowTestTag),
    )
}

/**
 * [EntryRow]'s icon/color/subtitle triplet for one [EntryType] — see [entryVisuals].
 * [tint] and [containerColor] are always resolved FROM [BiyuyoSemanticColors]
 * at the call site, never a literal — this type only carries the already-
 * token-sourced value one call deeper, the same "caller resolves the token,
 * component only carries/paints it" split [EntryRow.iconContainerColor]
 * itself documents.
 */
private data class EntryVisuals(
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color?,
    val subtitle: String,
)

/**
 * Resolves the icon, semantic color and subtitle tag for [entryType] — pure,
 * so the mapping is testable (and triangulable) without a Compose host.
 */
private fun entryVisuals(entryType: EntryType, semanticColors: BiyuyoSemanticColors): EntryVisuals = when (entryType) {
    EntryType.INCOME -> EntryVisuals(
        icon = BiyuyoSemanticIcons.income,
        tint = semanticColors.income.fg,
        containerColor = semanticColors.income.bg,
        subtitle = DashboardLabels.ENTRY_TYPE_INCOME,
    )
    EntryType.EXPENSE -> EntryVisuals(
        icon = BiyuyoSemanticIcons.expense,
        tint = semanticColors.expense.fg,
        containerColor = semanticColors.expense.bg,
        subtitle = DashboardLabels.ENTRY_TYPE_EXPENSE,
    )
    EntryType.TRANSFER -> EntryVisuals(
        icon = BiyuyoSemanticIcons.transfer,
        tint = semanticColors.transfer.fg,
        containerColor = semanticColors.transfer.bg,
        subtitle = DashboardLabels.ENTRY_TYPE_TRANSFER,
    )
    EntryType.ADJUSTMENT -> EntryVisuals(
        icon = BiyuyoSemanticIcons.adjustment,
        tint = semanticColors.adjustment.fg,
        containerColor = semanticColors.adjustment.bg,
        subtitle = DashboardLabels.ENTRY_TYPE_ADJUSTMENT,
    )
}

/**
 * Maps one bucket to a chart wedge. `categoryId == null` is the synthetic
 * "Otros" bucket [DashboardHomeService][com.myfinances.reporting.domain.DashboardHomeService]
 * always places last — painted [otrosColor] (itself resolved from
 * `BiyuyoTheme.colors.onSurface3` at the call site, never a literal), never a
 * 6th palette hue (design D-C). [palette] is likewise always
 * `BiyuyoTheme.categoryPalette` — a `List<Color>` parameter only to keep this
 * function pure/testable, not an invitation to pass a hand-picked color list.
 * [index] indexes directly into [palette] for every named bucket, which is
 * safe because `:feature:ledger`'s own [CategoryPaletteGuardTest] pins
 * `palette.size >= MAX_NAMED_CATEGORIES`.
 *
 * [DonutSlice.value] only needs to be proportional within one call's slice
 * list (its own contract), so `sharePercent.floatValue(exactRequired = false)`
 * — bignum's own binary conversion, not a `toStringExpanded()` round-trip —
 * is a safe display-only cast: this Float only ever drives a Canvas sweep
 * angle, never a monetary comparison (`myfinances-money`).
 */
private fun CategoryShare.toDonutSlice(index: Int, palette: List<Color>, otrosColor: Color): DonutSlice =
    DonutSlice(
        value = sharePercent.floatValue(exactRequired = false),
        color = if (categoryId == null) otrosColor else palette[index],
        label = categoryName,
    )
