package com.myfinances.ui.chip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.surfaceBorderWidth
import com.myfinances.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The length of one dash and of the gap after it, in the outline of [AddChip].
 * Calibrations rather than tokens: nothing else in the kit draws a dashed
 * line. They approximate how a browser draws a one-pixel dashed border, the
 * way the reference screen's own add chip is drawn: a dash and a gap of about
 * three times the stroke.
 */
private val addChipDashLength: Dp = 3.dp
private val addChipDashGap: Dp = 3.dp

/**
 * Draws a dashed outline in [color] along the edge of [shape], inside the
 * bounds so the stroke is never clipped by the chip's own edge. Compose's own
 * `border` cannot dash, which is the only reason this exists.
 */
private fun Modifier.dashedOutline(color: Color, shape: Shape): Modifier =
    drawWithCache {
        val strokeWidth = surfaceBorderWidth.toPx()
        val dashed = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(addChipDashLength.toPx(), addChipDashGap.toPx()),
            ),
        )
        val path = Path().apply {
            addOutline(
                shape.createOutline(
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    layoutDirection = layoutDirection,
                    density = this@drawWithCache,
                ),
            )
        }
        onDrawWithContent {
            drawContent()
            translate(left = strokeWidth / 2, top = strokeWidth / 2) {
                drawPath(path, color, style = dashed)
            }
        }
    }

/**
 * The "add" companion to [Chip]: a dashed, unfilled pill that reads as a plus
 * before [label] and says "there is room for one more here". The entry form
 * puts one after the tag chips; tapping it is how a tag gets added.
 *
 * It has no fill and takes no surface tier: the dashed outline is what marks it
 * as a slot rather than a value, and a filled pill would read as one more tag.
 * [tint] colours the outline and the label together, so the form can hand it
 * the colour of the entry type.
 *
 * The plus belongs to the component, not to the copy: callers pass the bare
 * noun ("Etiqueta") and every add chip in the app then looks the same.
 */
@Composable
fun AddChip(
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.pill
    // The press growth is driven off the same source `clickable` reports into,
    // so it follows the real press lifecycle, including a cancelled gesture.
    val interactionSource = remember { MutableInteractionSource() }

    BasicText(
        text = "+ $label",
        modifier = modifier
            .pressGrowth(interactionSource)
            .dashedOutline(tint, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        style = typography.label.copy(color = tint),
    )
}

@Preview
@Composable
private fun AddChipLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        AddChip(label = "Etiqueta", tint = BiyuyoTheme.semanticColors.expense.fg, onClick = {})
    }
}

@Preview
@Composable
private fun AddChipDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        AddChip(label = "Etiqueta", tint = BiyuyoTheme.semanticColors.expense.fg, onClick = {})
    }
}
