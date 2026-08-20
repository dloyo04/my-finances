package com.myfinances.feature.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.LockSimple
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Tag
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.entitySwatchFor
import com.myfinances.designsystem.dimension.collapseCaretIconSize
import com.myfinances.designsystem.dimension.emptyStateIconSize
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.ui.button.FilledIconButton
import com.myfinances.ui.card.CollapseCaret
import com.myfinances.ui.card.CollapsibleGroupCard
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.tile.EntitySwatchTile
import com.myfinances.ui.tile.EntityTiles
import com.myfinances.ui.toggle.SegmentedToggle

/**
 * The column the caret sits in, whether or not a caret is drawn there. Roots
 * with no children still reserve it, which is what keeps every tile in the list
 * on one vertical line instead of shifting left on childless rows.
 */
private val leaderColumnWidth: Dp = 18.dp

/** The glyph in a row's trailing action, one step down from the row's own tile. */
private val rowActionIconSize: Dp = 17.dp

/** How far a child row is inset past its parent's tile. */
private val childRowIndent: Dp = 40.dp

/**
 * The categories screen.
 *
 * Dumb: a pure function of [state] plus callbacks, with no ViewModel lookup
 * inside it. The container half is `CategoriesRoute`.
 *
 * Every product rule this screen touches was decided somewhere else and arrives
 * already answered — which sentence an empty list shows, whether a row may be
 * archived, what a breadcrumb reads. [onArchiveClick] fires for a system
 * category too, carrying the lock glyph: the screen reports that the user asked,
 * and the state holder is what knows the answer is no. A screen that checked
 * `isSystem` before calling back would be the second place that rule lived, and
 * the two would drift.
 */
@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    onTabSelect: (CategoriesTab) -> Unit,
    onToggleGroup: (String) -> Unit,
    onRowClick: (String) -> Unit,
    onArchiveClick: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = CategoriesLabels.TITLE,
                style = typography.headline.copy(color = colors.onSurface),
            )
            FilledIconButton(
                icon = PhosphorIcons.Regular.Plus,
                contentDescription = CategoriesLabels.ADD_DESCRIPTION,
                onClick = onAddClick,
            )
        }

        SegmentedToggle(
            options = listOf(CategoriesLabels.TAB_ACTIVE, CategoriesLabels.TAB_ARCHIVED),
            selectedIndex = CategoriesTab.entries.indexOf(state.tab),
            onSelect = { index -> onTabSelect(CategoriesTab.entries[index]) },
            modifier = Modifier.padding(horizontal = spacing.lg),
        )

        if (state.emptyReason != null) {
            EmptyState(reason = state.emptyReason)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.lg,
                    end = spacing.lg,
                    bottom = spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                items(items = state.groups, key = { group -> group.root.id }) { group ->
                    val expanded = group.root.id !in state.collapsedIds
                    CollapsibleGroupCard(
                        expanded = expanded && group.children.isNotEmpty(),
                        onHeaderClick = { onRowClick(group.root.id) },
                        header = {
                            CategoryRootRow(
                                row = group.root,
                                expanded = expanded,
                                hasChildren = group.children.isNotEmpty(),
                                onToggle = { onToggleGroup(group.root.id) },
                                onActionClick = { onArchiveClick(group.root.id) },
                            )
                        },
                    ) {
                        group.children.forEach { child ->
                            CategoryChildRow(
                                row = child,
                                onClick = { onRowClick(child.id) },
                                onActionClick = { onArchiveClick(child.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A root row: the leader column, the tile, the name with whatever has to be said
 * under it, and the trailing action.
 *
 * The caret carries its own click rather than sharing the row's. Tapping the
 * name opens the category; only the caret opens the group — the reference gives
 * a root two different destinations and the caret is the one that names which.
 */
@Composable
private fun CategoryRootRow(
    row: CategoryRowUiState,
    expanded: Boolean,
    hasChildren: Boolean,
    onToggle: () -> Unit,
    onActionClick: () -> Unit,
) {
    val spacing = BiyuyoTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.md, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.size(leaderColumnWidth),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasChildren) {
                CollapseCaret(
                    icon = PhosphorIcons.Regular.CaretRight,
                    expanded = expanded,
                    modifier = Modifier
                        .size(collapseCaretIconSize)
                        .clickable(onClick = onToggle)
                        .semantics {
                            contentDescription = if (expanded) {
                                CategoriesLabels.COLLAPSE_DESCRIPTION
                            } else {
                                CategoriesLabels.EXPAND_DESCRIPTION
                            }
                        },
                )
            }
        }
        CategoryIdentity(row = row, modifier = Modifier.weight(1f))
        RowAction(row = row, onClick = onActionClick)
    }
}

@Composable
private fun CategoryChildRow(
    row: CategoryRowUiState,
    onClick: () -> Unit,
    onActionClick: () -> Unit,
) {
    val spacing = BiyuyoTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = childRowIndent, end = spacing.md)
            .padding(vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        CategoryIdentity(
            row = row,
            modifier = Modifier.weight(1f),
            nested = true,
        )
        RowAction(row = row, onClick = onActionClick)
    }
}

/**
 * The tile and the text beside it — the part of a row that says WHICH category
 * this is, shared by both depths so a root and a child cannot drift apart.
 */
@Composable
private fun CategoryIdentity(
    row: CategoryRowUiState,
    modifier: Modifier = Modifier,
    nested: Boolean = false,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val swatch = entitySwatchFor(row.colorKey.orEmpty()) ?: entitySwatchFor("green")!!

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        EntitySwatchTile(
            icon = entityIconFor(row.iconKey),
            swatch = swatch,
            metrics = if (nested) EntityTiles.nestedRow else EntityTiles.row,
        )
        Column {
            BasicText(
                text = row.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (nested) {
                    typography.label.copy(color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                } else {
                    typography.body.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
                },
            )
            row.breadcrumb?.let { breadcrumb ->
                BasicText(
                    text = breadcrumb,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = typography.caption.copy(color = colors.onSurface3),
                )
            }
            if (row.isSystem) {
                BasicText(
                    text = CategoriesLabels.SYSTEM_ROW_NOTE,
                    style = typography.caption.copy(color = colors.onSurface3),
                )
            }
        }
    }
}

/**
 * The trailing affordance. A system category shows a lock and still reports its
 * taps: refusing here would hide the explanation the user needs, which is the
 * one thing the blocked dialog exists to give them.
 */
@Composable
private fun RowAction(
    row: CategoryRowUiState,
    onClick: () -> Unit,
) {
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val description: String
    when {
        row.isSystem -> {
            icon = PhosphorIcons.Regular.LockSimple
            description = CategoriesLabels.SYSTEM_LOCKED_DESCRIPTION
        }

        row.breadcrumb != null -> {
            icon = PhosphorIcons.Regular.ArrowCounterClockwise
            description = CategoriesLabels.UNARCHIVE_ACTION_DESCRIPTION
        }

        else -> {
            icon = PhosphorIcons.Regular.Archive
            description = CategoriesLabels.ARCHIVE_ACTION_DESCRIPTION
        }
    }

    BiyuyoIcon(
        icon = icon,
        contentDescription = "$description ${row.name}",
        tint = BiyuyoTheme.colors.onSurface3,
        size = rowActionIconSize,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun EmptyState(reason: CategoriesEmptyReason) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    val icon = when (reason) {
        CategoriesEmptyReason.NoCategoriesYet -> PhosphorIcons.Regular.Tag
        CategoriesEmptyReason.NothingArchived -> PhosphorIcons.Regular.Archive
    }
    val title = when (reason) {
        CategoriesEmptyReason.NoCategoriesYet -> CategoriesLabels.EMPTY_NONE_TITLE
        CategoriesEmptyReason.NothingArchived -> CategoriesLabels.EMPTY_ARCHIVED_TITLE
    }
    val body = when (reason) {
        CategoriesEmptyReason.NoCategoriesYet -> CategoriesLabels.EMPTY_NONE_BODY
        CategoriesEmptyReason.NothingArchived -> CategoriesLabels.EMPTY_ARCHIVED_BODY
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.xl)
            .padding(top = spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BiyuyoIcon(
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
