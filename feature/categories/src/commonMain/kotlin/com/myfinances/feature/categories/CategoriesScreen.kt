package com.myfinances.feature.categories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Archive
import com.adamglin.phosphoricons.regular.ArrowElbowDownRight
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.LockSimple
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.TreeStructure
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.entitySwatchOrFallback
import com.myfinances.designsystem.dimension.collapseCaretIconSize
import com.myfinances.designsystem.dimension.dockClearance
import com.myfinances.designsystem.dimension.emptyStateIconSize
import com.myfinances.designsystem.dimension.rowActionIconSize
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.icon.entityIconFor
import com.myfinances.ui.button.IconActionButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.card.CollapseCaret
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.divider.NothingDottedHorizontalDivider
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.modal.AlertTone
import com.myfinances.ui.modal.BiyuyoAlertDialog
import com.myfinances.ui.modal.BiyuyoBottomSheet
import com.myfinances.ui.modal.SheetOptionRow
import com.myfinances.ui.tile.EntitySwatchTile
import com.myfinances.ui.tile.EntityTiles
import com.myfinances.ui.toggle.SegmentedToggle

/**
 * The column the caret sits in, whether or not a caret is drawn there. Roots
 * with no children still reserve it, which is what keeps every tile in the list
 * on one vertical line instead of shifting left on childless rows.
 *
 * Measured off the categories reference screen, not picked from the spacing
 * scale: it is the width of one specific glyph's gutter in one row layout, so
 * a spacing token would let an unrelated screen inherit a number that only
 * means something here.
 */
private val leaderColumnWidth: Dp = 18.dp

/**
  * How far a child row is inset past its parent's tile.
  *
  * Measured off the reference screen. Not a spacing token because it is not a
  * gap between two things — it is the distance that lines a child up under its
  * parent's label, and it changes only if that tile's geometry does.
  */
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
    onDismissDialog: () -> Unit,
    onConfirmArchive: (String) -> Unit,
    onAddRootChosen: () -> Unit,
    onRootKindChosen: (CategoryKind) -> Unit,
    onBackToAddChoice: () -> Unit,
    onAddChild: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        CategoriesContent(
            state = state,
            onTabSelect = onTabSelect,
            onToggleGroup = onToggleGroup,
            onRowClick = onRowClick,
            onArchiveClick = onArchiveClick,
            onAddClick = onAddClick,
        )
        CategoriesOverlay(
            dialog = state.dialog,
            onDismiss = onDismissDialog,
            onConfirmArchive = onConfirmArchive,
            onAddRootChosen = onAddRootChosen,
            onRootKindChosen = onRootKindChosen,
            onBackToAddChoice = onBackToAddChoice,
            onAddChild = onAddChild,
        )
    }
}

@Composable
private fun CategoriesContent(
    state: CategoriesUiState,
    onTabSelect: (CategoriesTab) -> Unit,
    onToggleGroup: (String) -> Unit,
    onRowClick: (String) -> Unit,
    onArchiveClick: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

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
                    text = CategoriesLabels.TITLE.uppercase(),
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
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = CategoriesLabels.ADD_DESCRIPTION,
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
                CategoriesTab.Active to CategoriesLabels.TAB_ACTIVE.uppercase(),
                CategoriesTab.Archived to CategoriesLabels.TAB_ARCHIVED.uppercase(),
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
            EmptyState(reason = state.emptyReason, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = spacing.xl,
                    end = spacing.xl,
                    bottom = dockClearance + spacing.xxl,
                ),
            ) {
                items(items = state.groups, key = { group -> group.root.id }) { group ->
                    val expanded = group.root.id !in state.collapsedIds
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRowClick(group.root.id) },
                        ) {
                            CategoryRootRow(
                                row = group.root,
                                expanded = expanded,
                                hasChildren = group.descendants.isNotEmpty(),
                                onToggle = { onToggleGroup(group.root.id) },
                                onActionClick = { onArchiveClick(group.root.id) },
                            )
                        }
                        if (expanded && group.descendants.isNotEmpty()) {
                            group.descendants.forEach { descendant ->
                                CategoryChildRow(
                                    row = descendant,
                                    onClick = { onRowClick(descendant.id) },
                                    onActionClick = { onArchiveClick(descendant.id) },
                                )
                            }
                        }
                        NothingDottedHorizontalDivider()
                    }
                }
            }
        }
    }
}

/**
 * Whatever is sitting over the list.
 *
 * Both dialogs are the SAME component with a different `cancelLabel`, which is
 * the whole difference between the two jobs: with a cancel it is a question and
 * dismissing is an answer; without one it is an acknowledgement, where there is
 * nothing to decide and a cancel button would invent a decision.
 *
 * Archiving is [AlertTone.Caution] rather than destructive, against the
 * reference — which draws an amber badge and a red confirm in the same dialog
 * and so contradicts itself. Archiving is reversible, and the copy says so two
 * lines above the button. Painting a reversible action red teaches that red
 * does not mean irreversible, which spends the one signal that has to still
 * work when something really cannot be undone.
 */
@Composable
private fun CategoriesOverlay(
    dialog: CategoriesDialog?,
    onDismiss: () -> Unit,
    onConfirmArchive: (String) -> Unit,
    onAddRootChosen: () -> Unit,
    onRootKindChosen: (CategoryKind) -> Unit,
    onBackToAddChoice: () -> Unit,
    onAddChild: () -> Unit,
) {
    BiyuyoAlertDialog(
        visible = dialog is CategoriesDialog.ConfirmArchive,
        icon = PhosphorIcons.Regular.Archive,
        title = (dialog as? CategoriesDialog.ConfirmArchive)
            ?.let { CategoriesLabels.archiveDialogTitle(it.name) }
            .orEmpty(),
        message = CategoriesLabels.ARCHIVE_DIALOG_BODY,
        confirmLabel = CategoriesLabels.ARCHIVE_DIALOG_CONFIRM,
        cancelLabel = CategoriesLabels.CANCEL,
        tone = AlertTone.Caution,
        onConfirm = {
            (dialog as? CategoriesDialog.ConfirmArchive)?.let { onConfirmArchive(it.categoryId) }
        },
        onDismiss = onDismiss,
    )

    BiyuyoAlertDialog(
        visible = dialog is CategoriesDialog.SystemBlocked,
        icon = PhosphorIcons.Regular.LockSimple,
        title = (dialog as? CategoriesDialog.SystemBlocked)
            ?.let { CategoriesLabels.blockedDialogTitle(it.name) }
            .orEmpty(),
        message = CategoriesLabels.BLOCKED_DIALOG_BODY,
        confirmLabel = CategoriesLabels.BLOCKED_DIALOG_CONFIRM,
        tone = AlertTone.Neutral,
        onConfirm = onDismiss,
        onDismiss = onDismiss,
    )

    AddChoiceSheet(
        visible = dialog is CategoriesDialog.AddChoice || dialog is CategoriesDialog.AddRootKind,
        onKindStep = dialog is CategoriesDialog.AddRootKind,
        onDismiss = onDismiss,
        onAddRootChosen = onAddRootChosen,
        onRootKindChosen = onRootKindChosen,
        onBackToAddChoice = onBackToAddChoice,
        onAddChild = onAddChild,
    )
}

/**
 * One sheet across both steps, not two — the content swaps underneath a single
 * [BiyuyoBottomSheet] so the sheet itself never re-enters, only what it holds.
 * [onKindStep] selects which step is drawn; the sheet stays visible for both.
 */
@Composable
private fun AddChoiceSheet(
    visible: Boolean,
    onKindStep: Boolean,
    onDismiss: () -> Unit,
    onAddRootChosen: () -> Unit,
    onRootKindChosen: (CategoryKind) -> Unit,
    onBackToAddChoice: () -> Unit,
    onAddChild: () -> Unit,
) {
    val motion = BiyuyoTheme.motion

    BiyuyoBottomSheet(visible = visible, onDismiss = onDismiss) {
        AnimatedContent(
            targetState = onKindStep,
            transitionSpec = {
                if (targetState) {
                    slideInHorizontally(tween(motion.standard, easing = motion.enter)) { it } + fadeIn(
                        tween(motion.standard, easing = motion.enter),
                    ) togetherWith slideOutHorizontally(
                        tween(motion.quick, easing = motion.exit),
                    ) { -it } + fadeOut(tween(motion.quick, easing = motion.exit))
                } else {
                    slideInHorizontally(tween(motion.standard, easing = motion.enter)) { -it } + fadeIn(
                        tween(motion.standard, easing = motion.enter),
                    ) togetherWith slideOutHorizontally(
                        tween(motion.quick, easing = motion.exit),
                    ) { it } + fadeOut(tween(motion.quick, easing = motion.exit))
                }
            },
        ) { showKindStep ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BiyuyoTheme.spacing.xl, vertical = BiyuyoTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md),
            ) {
                if (showKindStep) {
                    AddKindStep(onRootKindChosen = onRootKindChosen, onBack = onBackToAddChoice)
                } else {
                    AddChoiceStep(onAddRootChosen = onAddRootChosen, onAddChild = onAddChild, onDismiss = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun AddChoiceStep(
    onAddRootChosen: () -> Unit,
    onAddChild: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
        BasicText(
            text = CategoriesLabels.ADD_SHEET_TITLE.uppercase(),
            style = typography.display.copy(fontSize = 15.sp, color = colors.onSurface),
        )
    }
    NothingDottedHorizontalDivider()
    SheetOptionRow(
        icon = PhosphorIcons.Regular.TreeStructure,
        title = CategoriesLabels.ADD_ROOT_TITLE,
        description = CategoriesLabels.ADD_ROOT_BODY,
        trailingIcon = PhosphorIcons.Regular.CaretRight,
        onClick = onAddRootChosen,
    )
    NothingDottedHorizontalDivider()
    SheetOptionRow(
        icon = PhosphorIcons.Regular.ArrowElbowDownRight,
        title = CategoriesLabels.ADD_CHILD_TITLE,
        description = CategoriesLabels.ADD_CHILD_BODY,
        trailingIcon = PhosphorIcons.Regular.CaretRight,
        onClick = onAddChild,
    )
    NothingDottedHorizontalDivider()
    TextButton(
        label = CategoriesLabels.CANCEL,
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AddKindStep(
    onRootKindChosen: (CategoryKind) -> Unit,
    onBack: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
        BasicText(
            text = CategoriesLabels.ADD_KIND_STEP_TITLE.uppercase(),
            style = typography.display.copy(fontSize = 15.sp, color = colors.onSurface),
        )
    }
    NothingDottedHorizontalDivider()
    SheetOptionRow(
        icon = BiyuyoSemanticIcons.income,
        title = CategoriesLabels.ADD_KIND_INCOME_TITLE,
        description = CategoriesLabels.ADD_KIND_INCOME_BODY,
        trailingIcon = PhosphorIcons.Regular.CaretRight,
        onClick = { onRootKindChosen(CategoryKind.INCOME) },
    )
    NothingDottedHorizontalDivider()
    SheetOptionRow(
        icon = BiyuyoSemanticIcons.expense,
        title = CategoriesLabels.ADD_KIND_EXPENSE_TITLE,
        description = CategoriesLabels.ADD_KIND_EXPENSE_BODY,
        trailingIcon = PhosphorIcons.Regular.CaretRight,
        onClick = { onRootKindChosen(CategoryKind.EXPENSE) },
    )
    NothingDottedHorizontalDivider()
    TextButton(
        label = CategoriesLabels.BACK,
        onClick = onBack,
        modifier = Modifier.fillMaxWidth(),
    )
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
            // One indent per level, so a grandchild sits under its own parent
            // rather than beside it. `coerceAtLeast(1)` because this row only
            // ever draws a descendant — a depth of 0 here would be a root
            // rendered as a child, and indenting it by nothing would hide that.
            .padding(start = childRowIndent * row.depth.coerceAtLeast(1), end = spacing.md)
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
    val swatch = entitySwatchOrFallback(row.colorKey)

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

    IconActionButton(
        icon = icon,
        contentDescription = "$description ${row.name}",
        onClick = onClick,
        size = rowActionIconSize,
    )
}

@Composable
private fun EmptyState(reason: CategoriesEmptyReason, modifier: Modifier = Modifier) {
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
        modifier = modifier
            .fillMaxWidth()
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
