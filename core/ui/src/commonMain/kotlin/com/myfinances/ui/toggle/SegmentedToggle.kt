package com.myfinances.ui.toggle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.dimension.BiyuyoOpacity
import com.myfinances.designsystem.dimension.compactGlyphIconSize
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.icon.BiyuyoIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

private val segmentedTogglePadding = 4.dp

/**
 * The vertical padding of a segment that carries a glyph, measured from
 * `AddEntry.dc.html` (`11px 4px`). It is off the spacing scale, and it is this
 * control's own internal padding rather than a caller's choice, so it stays a
 * calibrated constant here. A label-only toggle keeps [segmentedTogglePadding]
 * on all sides, exactly as it always drew.
 */
private val iconSegmentVerticalPadding: Dp = 11.dp

/**
 * One segment of the icon variant of [SegmentedToggle]: a [label] and, when the
 * caller has one, the [icon] that sits before it. The glyph is the non-colour
 * channel that tells the segments apart, so an option with an icon should
 * always be a meaningful one (income, expense, transfer), never a decoration.
 */
data class SegmentedOption(
    val label: String,
    val icon: ImageVector? = null,
)

/**
 * A pill-tracked option switch (e.g. AddEntry's Ingreso/Gasto/Transferencia
 * tabs). Every option shares equal weight; exactly one renders as a solid,
 * tinted thumb — the rest are transparent, muted labels, mirroring
 * [com.myfinances.ui.chip.Chip]'s two-state paint contract but scoped to a
 * single selected index instead of an independent boolean per pill.
 *
 * [tint] overrides the active thumb's fill (e.g. AddEntry tints its three
 * tabs income green / expense coral / transfer blue). `null` (the default)
 * falls back to [com.myfinances.designsystem.BiyuyoTheme.colors]' `primary`,
 * same "neutral unless the caller opts in" contract as [com.myfinances.ui.chip.Chip]'s
 * `tint`.
 *
 * The active label color comes from [onColorFor], not a fixed [Color.White] —
 * same rationale as [com.myfinances.ui.chip.Chip]'s selected fill: the thumb
 * fill can be light enough (the dark theme's semantic accents are) that a
 * hardcoded white label would disappear on it.
 *
 * [style] follows the ambient [com.myfinances.designsystem.LocalSurfaceStyle],
 * like [com.myfinances.ui.chip.Chip]. On glass the track stays clear and the
 * active thumb becomes a tinted glass piece through [SurfaceRole.Selection] —
 * the slider-thumb treatment — instead of an opaque block.
 *
 * Choosing a segment is a user-triggered change, so the new thumb fades in and
 * its label eases to the colour that reads on it, over `motion.quick`, on every
 * tier; a settled toggle draws exactly what it always did.
 */
@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tint: Color? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val segments = remember(options) { options.map { SegmentedOption(label = it) } }
    SegmentedToggle(
        options = segments,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        tint = tint,
        enabled = true,
        style = style,
        modifier = modifier,
    )
}

/**
 * The same toggle with an optional glyph before each label, and a way to lock
 * it. AddEntry's Ingreso/Gasto/Transferir tabs are the first caller: each tab
 * pairs its label with a semantic icon, and in edit mode the whole toggle is
 * shown but cannot be changed.
 *
 * A disabled toggle ignores taps, so the selection stays where it was, and
 * fades as a whole (see [BiyuyoOpacity.disabled]) to read as locked rather than
 * broken. It still announces which segment is selected: locked is not hidden.
 *
 * Every other behaviour is documented on the [List] of [String] overload,
 * which delegates here.
 */
@Composable
fun SegmentedToggle(
    options: List<SegmentedOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tint: Color? = null,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val trackShape = BiyuyoTheme.shapes.input
    // Same split as ProgressBar: neutral-filled track on the solid tier,
    // CLEAR glass track on glass (hue-tinting the neutral grey turns muddy
    // over a refracted backdrop). The active thumb follows suit — an opaque
    // block on solid, a tinted glass piece (the slider-thumb treatment) on
    // glass.
    val onGlass = style !== SolidSurfaceStyle
    val trackTint = if (onGlass) null else colors.surfaceVariant
    // Only a toggle that actually carries glyphs takes the taller segments and
    // the gap between them; a label-only toggle keeps the metrics it always had.
    val hasIcons = options.any { it.icon != null }
    val segmentGap = if (hasIcons) spacing.xs else 0.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else BiyuyoOpacity.disabled)
            .then(style.surfaceModifier(trackShape, SurfaceRole.Card, tint = trackTint))
            .padding(segmentedTogglePadding),
        horizontalArrangement = Arrangement.spacedBy(segmentGap),
    ) {
        options.forEachIndexed { index, option ->
            SegmentedToggleSegment(
                option = option,
                active = index == selectedIndex,
                enabled = enabled,
                onClick = { onSelect(index) },
                // Same reason as the Filled button: the active thumb's fill can be
                // light (dark themes), so a hardcoded white label would vanish.
                fill = tint ?: colors.primary,
                inactiveContent = colors.onSurfaceVariant,
                hasIcons = hasIcons,
                style = style,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * What one segment paints with, as states so the toggle reads them at draw time
 * and a test can sample them mid-fade. [thumbAlpha] is how much of the selected
 * thumb is showing, 0 while unselected and 1 once selected.
 */
internal class SegmentPaint(val thumbAlpha: State<Float>, val content: State<Color>)

/**
 * A segment's thumb strength and label colour, eased to wherever [active]
 * sends them.
 *
 * The change is user-triggered, so it animates through the motion scale rather
 * than snapping: `quick` with the `enter` curve, since the segment is arriving
 * at its selected look. At rest the values are exactly the ones the toggle
 * always painted, so nothing about a settled frame changes.
 */
@Composable
internal fun rememberSegmentPaint(active: Boolean, fill: Color, inactiveContent: Color): SegmentPaint {
    val motion = BiyuyoTheme.motion
    val thumbAlpha = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(motion.quick, easing = motion.enter),
        label = "SegmentedToggleThumb",
    )
    val content = animateColorAsState(
        targetValue = if (active) onColorFor(fill) else inactiveContent,
        animationSpec = tween(motion.quick, easing = motion.enter),
        label = "SegmentedToggleLabel",
    )
    return SegmentPaint(thumbAlpha, content)
}

@Composable
private fun SegmentedToggleSegment(
    option: SegmentedOption,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    fill: Color,
    inactiveContent: Color,
    hasIcons: Boolean,
    style: SurfaceStyle,
    modifier: Modifier = Modifier,
) {
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val thumbShape = BiyuyoTheme.shapes.segment
    val verticalPadding = if (hasIcons) iconSegmentVerticalPadding else segmentedTogglePadding
    val paint = rememberSegmentPaint(active = active, fill = fill, inactiveContent = inactiveContent)
    val contentColor by paint.content
    val thumbAlpha by paint.thumbAlpha

    // The thumb is drawn only while some of it shows, and the fade layer wraps
    // it only while it is partway: a settled segment draws exactly the chain it
    // always did, whichever surface tier is active, so a tier's own rendering
    // never sits inside an extra layer at rest.
    val thumbModifier = if (thumbAlpha <= 0f) {
        Modifier
    } else {
        val surface = if (style === SolidSurfaceStyle) {
            Modifier.background(fill, thumbShape)
        } else {
            Modifier.then(style.surfaceModifier(thumbShape, SurfaceRole.Selection, tint = fill))
        }
        if (thumbAlpha < 1f) Modifier.alpha(thumbAlpha).then(surface) else surface
    }

    Row(
        modifier = modifier
            .then(thumbModifier)
            // `selectable`, not `clickable`: which segment is current is what a
            // screen reader, and a test, reads from a toggle.
            .selectable(selected = active, enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        option.icon?.let { icon ->
            BiyuyoIcon(icon = icon, contentDescription = null, tint = contentColor, size = compactGlyphIconSize)
        }
        BasicText(
            text = option.label,
            style = typography.label.copy(color = contentColor, fontWeight = FontWeight.Bold),
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleIngresoSelectedLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 0,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleGastoSelectedLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 1,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleTransferenciaSelectedLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 2,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.transfer.fg,
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleIngresoSelectedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 0,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleGastoSelectedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 1,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}

@Preview
@Composable
private fun SegmentedToggleTransferenciaSelectedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 2,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.transfer.fg,
        )
    }
}

/**
 * Proves `style` actually switches the track's fill tier, mirroring
 * `ChipGlassStyledPreview` in [com.myfinances.ui.chip.Chip].
 */
@Preview
@Composable
private fun SegmentedToggleGlassStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        SegmentedToggle(
            options = listOf("Ingreso", "Gasto", "Transferencia"),
            selectedIndex = 0,
            onSelect = {},
            style = BiyuyoTheme.surfaceStyle,
        )
    }
}

/** The AddEntry shape: a glyph before each label, each tab tinted by its own money role. */
@Preview
@Composable
private fun SegmentedToggleWithIconsLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        SegmentedToggle(
            options = listOf(
                SegmentedOption("Ingreso", BiyuyoSemanticIcons.income),
                SegmentedOption("Gasto", BiyuyoSemanticIcons.expense),
                SegmentedOption("Transferir", BiyuyoSemanticIcons.transfer),
            ),
            selectedIndex = 1,
            onSelect = {},
            tint = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}
