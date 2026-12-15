package com.nomoney.feature.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowsSplit
import com.adamglin.phosphoricons.regular.Money
import com.adamglin.phosphoricons.regular.Plus
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.color.entitySwatchOrFallback
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.dimension.emptyStateIconSize
import com.nomoney.designsystem.dimension.rowActionIconSize
import com.nomoney.designsystem.icon.entityIconFor
import com.nomoney.ui.button.IconActionButton
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.AlertTone
import com.nomoney.ui.modal.NoMoneyAlertDialog
import com.nomoney.ui.tile.EntitySwatchTile
import com.nomoney.ui.tile.EntityTiles
import com.nomoney.ui.toggle.SegmentedToggle

/**
 * The pill's own glyph, transcribed from the reference chip.
 *
 * Smaller than every icon token in the design system, and deliberately: it is
 * sized against the chip's 11sp caption rather than against a row, a tile or a
 * bar. Nothing else in the kit is a glyph inside running text, so there is no
 * second call site for it to share a token with.
 */
private val separateContextChipIconSize = 12.dp

/**
 * Measured off the reference chip, which sits at 2px vertically — half the
 * smallest step on the spacing scale. A calibration rather than a token: a pill
 * this short is the only thing in the kit that wants it, and rounding it up to
 * the scale would make the chip taller than the row it annotates.
 */
private val separateContextChipVerticalPadding = 2.dp

/**
 * The income sources list screen.
 *
 * Dumb: a pure function of [state] plus callbacks, with no ViewModel lookup
 * inside it. The container half is `SourcesRoute`.
 *
 * Deliberately FLAT — unlike `CategoriesScreen`, there is no group, no caret,
 * no indentation: income sources have no hierarchy, so every row here is a
 * sibling of every other, at the same level, each in its own `GroupedCard`
 * as the reference draws it.
 */
@Composable
fun SourcesScreen(
    state: SourcesUiState,
    onTabSelect: (SourcesTab) -> Unit,
    onRowClick: (String) -> Unit,
    onArchiveClick: (String) -> Unit,
    onAddClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmArchive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        SourcesContent(
            state = state,
            onTabSelect = onTabSelect,
            onRowClick = onRowClick,
            onArchiveClick = onArchiveClick,
            onAddClick = onAddClick,
        )
        SourcesOverlay(
            dialog = state.dialog,
            onDismiss = onDismissDialog,
            onConfirmArchive = onConfirmArchive,
        )
    }
}

@Composable
private fun SourcesContent(
    state: SourcesUiState,
    onTabSelect: (SourcesTab) -> Unit,
    onRowClick: (String) -> Unit,
    onArchiveClick: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl)
                .padding(top = spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                BasicText(
                    text = SourcesLabels.TITLE.uppercase(),
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primary, CircleShape)
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = SourcesLabels.ADD_DESCRIPTION,
                    tint = onColorFor(colors.primary),
                    size = 16.dp,
                )
            }
        }

        // Borderless Nothing tabs with Signal Red active dot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                SourcesTab.Active to SourcesLabels.TAB_ACTIVE.uppercase(),
                SourcesTab.Archived to SourcesLabels.TAB_ARCHIVED.uppercase(),
            ).forEach { (tab, label) ->
                val selected = state.tab == tab
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelect(tab) },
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
        }

        if (state.emptyReason != null) {
            EmptyState(reason = state.emptyReason)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.xl,
                    end = spacing.xl,
                    bottom = dockClearance + spacing.xxl,
                ),
            ) {
                item(key = "sources-grouped") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.card)
                            .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                            .padding(horizontal = spacing.lg, vertical = spacing.xs),
                    ) {
                        state.rows.forEachIndexed { idx, row ->
                            if (idx > 0) NothingDottedHorizontalDivider()
                            SourceRow(
                                row = row,
                                isArchivedTab = state.tab == SourcesTab.Archived,
                                onRowClick = { onRowClick(row.id) },
                                onActionClick = { onArchiveClick(row.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourcesOverlay(
    dialog: SourcesDialog?,
    onDismiss: () -> Unit,
    onConfirmArchive: (String) -> Unit,
) {
    NoMoneyAlertDialog(
        visible = dialog is SourcesDialog.ConfirmArchive,
        icon = PhosphorIcons.Regular.Archive,
        title = (dialog as? SourcesDialog.ConfirmArchive)
            ?.let { SourcesLabels.archiveDialogTitle(it.name) }
            .orEmpty(),
        message = SourcesLabels.ARCHIVE_DIALOG_BODY,
        confirmLabel = SourcesLabels.ARCHIVE_DIALOG_CONFIRM,
        cancelLabel = SourcesLabels.CANCEL,
        tone = AlertTone.Caution,
        onConfirm = {
            (dialog as? SourcesDialog.ConfirmArchive)?.let { onConfirmArchive(it.sourceId) }
        },
        onDismiss = onDismiss,
    )
}

/**
 * One row: the tile, the name, an optional separate-context pill, and the
 * trailing action — TWO-way, not the categories row's three-way, because a
 * source has no system/permanent concept at all.
 */
@Composable
private fun SourceRow(
    row: SourceRowUiState,
    isArchivedTab: Boolean,
    onRowClick: () -> Unit,
    onActionClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing
    val swatch = entitySwatchOrFallback(row.colorKey)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        EntitySwatchTile(icon = entityIconFor(row.iconKey), swatch = swatch, metrics = EntityTiles.row)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            BasicText(
                text = row.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = typography.body.copy(color = colors.onSurface, fontWeight = FontWeight.Bold),
            )
            row.monthlySummary?.let { summary ->
                BasicText(
                    text = summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
        }
        val icon = if (isArchivedTab) PhosphorIcons.Regular.ArrowCounterClockwise else PhosphorIcons.Regular.Archive
        val description = if (isArchivedTab) {
            SourcesLabels.UNARCHIVE_ACTION_DESCRIPTION
        } else {
            SourcesLabels.ARCHIVE_ACTION_DESCRIPTION
        }
        IconActionButton(
            icon = icon,
            contentDescription = "$description ${row.name}",
            onClick = onActionClick,
            size = rowActionIconSize,
        )
    }
}

/**
 * The "Contexto separado" pill under a row's name.
 *
 * Hand-rolled because neither kit pill fits: `StatusBadge` uppercases its text
 * and carries no glyph, and `Chip` is an interactive control that requires an
 * `onClick`. This one is a passive label with a leading glyph. If a second
 * screen wants the same thing, it belongs in `core/ui` as its own component.
 */
@Composable
private fun SeparateContextChip() {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Row(
        modifier = Modifier
            .background(colors.surfaceVariant, NoMoneyTheme.shapes.pill)
            .padding(horizontal = spacing.sm, vertical = separateContextChipVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        NoMoneyIcon(
            icon = PhosphorIcons.Regular.ArrowsSplit,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            size = separateContextChipIconSize,
        )
        BasicText(
            text = SourcesLabels.SEPARATE_CONTEXT_CHIP,
            style = typography.caption.copy(color = colors.onSurfaceVariant, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun EmptyState(reason: SourcesEmptyReason) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    val icon = when (reason) {
        SourcesEmptyReason.NoSourcesYet -> PhosphorIcons.Regular.Money
        SourcesEmptyReason.NothingArchived -> PhosphorIcons.Regular.Archive
    }
    val title = when (reason) {
        SourcesEmptyReason.NoSourcesYet -> SourcesLabels.EMPTY_NONE_TITLE
        SourcesEmptyReason.NothingArchived -> SourcesLabels.EMPTY_ARCHIVED_TITLE
    }
    val body = when (reason) {
        SourcesEmptyReason.NoSourcesYet -> SourcesLabels.EMPTY_NONE_BODY
        SourcesEmptyReason.NothingArchived -> SourcesLabels.EMPTY_ARCHIVED_BODY
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.xl)
            .padding(top = spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        NoMoneyIcon(
            icon = icon,
            contentDescription = null,
            tint = colors.onSurface3,
            size = emptyStateIconSize,
        )
        Spacer(modifier = Modifier.size(spacing.sm))
        BasicText(
            text = title,
            style = typography.body.copy(
                color = colors.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            text = body,
            style = typography.label.copy(
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
