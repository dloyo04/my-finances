package com.myfinances.ui.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.collapseCaretIconSize
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.motion.pressGrowth

/**
 * The option row's leading tile, transcribed from the add sheet: a 38 square.
 * One up from `infoRowIconTileSize`, because this tile carries a choice rather
 * than labelling a read-only value.
 */
private val optionTileSize: Dp = 38.dp

/**
 * The glyph inside [optionTileSize]. The reference does not specify it, so it
 * is set at half the tile — the ratio every other tile in the kit already
 * draws at, rather than a number invented for this one row.
 */
private val optionTileGlyphSize: Dp = 19.dp

/**
 * One choice on a bottom sheet that offers a few: a tile, a title, a line
 * explaining what picking it does, and a caret.
 *
 * The shape exists because the sheets in the design do not ask yes-or-no
 * questions — they ask WHICH, and each answer needs a sentence the title alone
 * cannot carry ("Categoría raíz" and "Subcategoría" are indistinguishable to
 * anyone who has not already built a tree).
 *
 * The whole row is the target, not the caret. A caret sized for reading is far
 * under the minimum touch target, and a row that looks tappable everywhere but
 * only responds at its right edge is worse than one that never looked tappable.
 *
 * Announced as a single unit: a screen reader reading tile, then title, then
 * body, then "caret" turns one choice into four stops. [description] is part of
 * the choice, so it is spoken with the title rather than as a separate node.
 */
@Composable
fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    description: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressGrowth(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            // Merged with an explicit description rather than cleared: clearing
            // would take the clickable's own semantics with it and leave the row
            // unreachable to a screen reader. Merging keeps the action and
            // replaces the four separate texts with one sentence.
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. $description"
            }
            .padding(vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(optionTileSize)
                .background(colors.surfaceVariant, BiyuyoTheme.shapes.iconTile),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(
                icon = icon,
                contentDescription = null,
                tint = colors.onSurface,
                size = optionTileGlyphSize,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            BasicText(
                text = title,
                style = typography.body.copy(
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold,
                ),
            )
            BasicText(
                text = description,
                style = typography.label.copy(color = colors.onSurfaceVariant),
            )
        }
        BiyuyoIcon(
            icon = trailingIcon,
            contentDescription = null,
            tint = colors.onSurface3,
            size = collapseCaretIconSize,
        )
    }
}
