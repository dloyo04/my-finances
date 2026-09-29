package com.myfinances.ui.form

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.tint
import com.myfinances.designsystem.icon.EntityIcon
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
 * Reports the chosen [EntityIcon] itself, never a list position: [selectedKey]
 * and the key on the tapped [EntityIcon] passed to [onSelect] are both stable
 * persisted keys, so reordering [icons] can never leave a stale selection
 * pointing at the wrong glyph. Mirrors [SwatchPickerRow]'s key-based contract
 * exactly — the two pickers sit side by side and only one of them could
 * previously report identity rather than a position.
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
    icons: List<EntityIcon>,
    selectedKey: String,
    onSelect: (EntityIcon) -> Unit,
    selectedTint: EntitySwatch,
    nameFor: (EntityIcon) -> String,
    modifier: Modifier = Modifier,
    columns: Int = iconPickerColumns,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val motion = BiyuyoTheme.motion
    val tint = selectedTint.tint()
    val selectionSpec = tween<Color>(motion.quick, easing = motion.enter)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        maxItemsInEachRow = columns,
    ) {
        icons.forEach { entityIcon ->
            val selected = entityIcon.key == selectedKey
            val interactionSource = remember(entityIcon.key) { MutableInteractionSource() }
            val cellFill by animateColorAsState(if (selected) tint else colors.surfaceVariant, selectionSpec)
            val cellBorderWidth by animateDpAsState(
                if (selected) pickerBorderWidth else 0.dp,
                tween(motion.quick, easing = motion.enter),
            )
            val glyphTint by animateColorAsState(
                if (selected) selectedTint.swatch else colors.onSurfaceVariant,
                selectionSpec,
            )
            Box(
                modifier = Modifier
                    // Weight rather than a fixed cell size: the reference lays
                    // this out as `repeat(6, 1fr)`, so the cells share the row
                    // and stay square at whatever width the screen gives them.
                    .weight(1f)
                    .aspectRatio(1f)
                    .background(
                        color = cellFill,
                        shape = RoundedCornerShape(iconCellRadius),
                    )
                    // The border GROWS in rather than fading from a substitute
                    // colour, the same way the swatch ring does: at zero there
                    // is nothing to draw, so an unselected cell needs no
                    // stand-in colour and its corners stay untouched.
                    .then(
                        if (cellBorderWidth > 0.dp) {
                            Modifier.border(
                                width = cellBorderWidth,
                                color = selectedTint.swatch,
                                shape = RoundedCornerShape(iconCellRadius),
                            )
                        } else {
                            Modifier
                        },
                    )
                    // `selectable`, not `clickable`: the reorder scenario needs
                    // to observe WHICH cell carries the selected semantics, and
                    // only `selectable` publishes that state for a test to read.
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(entityIcon) },
                    )
                    // Named for the same reason the swatches are: a grid of
                    // unlabelled glyphs is unreachable to anything that cannot
                    // see them, and a picker nobody can operate is worse than
                    // no picker.
                    .semantics { contentDescription = nameFor(entityIcon) },
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = entityIcon.icon,
                    contentDescription = null,
                    tint = glyphTint,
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
    val motion = BiyuyoTheme.motion
    val selectionSpec = tween<Dp>(motion.quick, easing = motion.enter)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        swatches.forEach { swatch ->
            val selected = swatch.key == selectedKey
            val interactionSource = remember(swatch.key) { MutableInteractionSource() }
            val ringWidth by animateDpAsState(if (selected) swatchRingWidth else 0.dp, selectionSpec)
            val checkProgress by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = tween(motion.quick, easing = if (selected) motion.enter else motion.exit),
            )
            Box(
                modifier = Modifier
                    .size(swatchSlotSize)
                    // Outermost first so it draws BEHIND the circle. The
                    // first attempt put the borders before the background in
                    // the chain, which paints the fill over them and leaves the
                    // selection invisible.
                    //
                    // The ring GROWS in rather than appearing: its width is what
                    // animates, so an unselected swatch needs no substitute
                    // colour to fade from — at zero there is nothing drawn.
                    // Guarded rather than applied unconditionally: `border` at
                    // zero width still strokes a hairline, which put a faint
                    // ring on all eight circles and marked nothing.
                    .then(
                        if (ringWidth > 0.dp) {
                            Modifier.border(ringWidth, swatch.swatch, CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    // `selectable`, not `clickable`: a radio-button role alone
                    // says an option exists, not which one is taken, so anything
                    // reading semantics could not tell the chosen colour from
                    // the rest — and colour is the only thing separating them.
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(swatch) },
                    )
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
                    // Faded and scaled rather than added and removed: the check
                    // sits inside a fixed circle, so keeping it in the tree at
                    // zero alpha costs no layout and lets the mark grow into
                    // place instead of blinking on.
                    BiyuyoIcon(
                        icon = PhosphorIcons.Regular.Check,
                        contentDescription = null,
                        tint = colors.switchKnob,
                        size = swatchCheckSize,
                        modifier = Modifier
                            .alpha(checkProgress)
                            .scale(checkProgress),
                    )
                }
            }
        }
    }
}
