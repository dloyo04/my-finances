package com.myfinances.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.tint
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Check
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * The icon grid's own figures, transcribed from `CategoriaEdit.dc.html`: six
 * columns, square cells at radius 13 holding a 20 glyph, with a 1.5 border.
 */
private const val iconPickerColumns = 6
private val iconCellRadius: Dp = 13.dp
private val iconCellGlyphSize: Dp = 20.dp
private val pickerBorderWidth: Dp = 1.5.dp

/** The colour circles: 36 across, with a 2/4 gap ring marking the selection. */
private val swatchCircleSize: Dp = 36.dp
private val swatchCheckSize: Dp = 18.dp
private val swatchRingGap: Dp = 2.dp
private val swatchRingWidth: Dp = 4.dp

/**
 * The ring is drawn OUTSIDE the circle, so its space is reserved on every
 * swatch whether or not that one is selected. Reserving it only when selected
 * would resize the target and shuffle the whole row on each tap.
 */
private val swatchSlotSize: Dp = swatchCircleSize + (swatchRingGap + swatchRingWidth) * 2

/**
 * The grid a user picks an entity's icon from.
 *
 * [selectedTint] is the CHOSEN COLOUR, not a fixed accent: the selected cell
 * previews the icon and the colour together, so the grid answers "what will
 * this look like" rather than only "which one is selected".
 *
 * Unselected cells carry a TRANSPARENT border of the same width as the
 * selected one's. Without it, selecting a cell would add 1.5 of border and
 * shift every cell in the grid — a layout jump on every tap.
 *
 * [nameFor] has no default, on the same reasoning as [SwatchPickerRow]'s.
 */
@Composable
fun IconPickerGrid(
    icons: List<ImageVector>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selectedTint: EntitySwatch,
    nameFor: (Int) -> String,
    modifier: Modifier = Modifier,
    columns: Int = iconPickerColumns,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val tint = selectedTint.tint()

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        maxItemsInEachRow = columns,
    ) {
        icons.forEachIndexed { index, icon ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    // Weight rather than a fixed cell size: the reference lays
                    // this out as `repeat(6, 1fr)`, so the cells share the row
                    // and stay square at whatever width the screen gives them.
                    .weight(1f)
                    .aspectRatio(1f)
                    .background(
                        color = if (selected) tint else colors.surfaceVariant,
                        shape = RoundedCornerShape(iconCellRadius),
                    )
                    .border(
                        width = pickerBorderWidth,
                        color = if (selected) selectedTint.swatch else Color.Transparent,
                        shape = RoundedCornerShape(iconCellRadius),
                    )
                    .clickable(role = Role.RadioButton) { onSelect(index) }
                    // Named for the same reason the swatches are: a grid of
                    // unlabelled glyphs is unreachable to anything that cannot
                    // see them, and a picker nobody can operate is worse than
                    // no picker.
                    .semantics { contentDescription = nameFor(index) },
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = if (selected) selectedTint.swatch else colors.onSurfaceVariant,
                    size = iconCellGlyphSize,
                )
            }
        }
        // Keeps a short last row's cells the same width as a full row's.
        // FlowRow shares the line between whatever is on it, so three icons on
        // the final row would each render at a sixth's worth of grid but a
        // third's worth of width — twice the size of every cell above them.
        repeat((columns - icons.size % columns) % columns) {
            Box(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * The row a user picks an entity's colour from.
 *
 * The selection is marked TWICE — a ring around the circle and a check inside
 * it — because a ring alone distinguishes the chosen colour only by shape at
 * the edge of a small target, and a user who cannot separate two similar hues
 * would have nothing else to go on. The check is the second channel, the same
 * rule the rest of the kit follows for semantic colour.
 *
 * The ring is drawn as a GAP ring — surface, then the colour — so it reads as
 * a halo rather than as a thicker circle, and so the swatch's own colour is
 * never touching the ring that marks it.
 *
 * [nameFor] has no default on purpose: see the note at the semantics call.
 */
@Composable
fun SwatchPickerRow(
    swatches: List<EntitySwatch>,
    selectedKey: String,
    onSelect: (EntitySwatch) -> Unit,
    nameFor: (EntitySwatch) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        swatches.forEach { swatch ->
            val selected = swatch.key == selectedKey
            Box(
                modifier = Modifier
                    .size(swatchSlotSize)
                    .then(
                        // Outermost first so it draws BEHIND the circle. The
                        // first attempt put the borders before the background
                        // in the chain, which paints the fill over them and
                        // leaves the selection invisible.
                        if (selected) {
                            Modifier.border(swatchRingWidth, swatch.swatch, CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable(role = Role.RadioButton) { onSelect(swatch) }
                    // Named by the CALLER, deliberately without a default.
                    // Colour is the only thing telling these circles apart, so
                    // anything that cannot see it has nothing at all — and the
                    // obvious shortcut, announcing `swatch.key`, would read an
                    // internal persistence identifier out loud.
                    .semantics { contentDescription = nameFor(swatch) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(swatchCircleSize)
                        .background(swatch.swatch, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        BiyuyoIcon(
                            icon = PhosphorIcons.Regular.Check,
                            contentDescription = null,
                            tint = colors.switchKnob,
                            size = swatchCheckSize,
                        )
                    }
                }
            }
        }
    }
}
