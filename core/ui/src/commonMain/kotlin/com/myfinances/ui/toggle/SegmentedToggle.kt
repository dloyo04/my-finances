package com.myfinances.ui.toggle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.color.onColorFor
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

private val segmentedTogglePadding = 4.dp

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
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val trackShape = BiyuyoTheme.shapes.input
    val thumbShape = BiyuyoTheme.shapes.segment
    // Same split as ProgressBar: neutral-filled track on the solid tier,
    // CLEAR glass track on glass (hue-tinting the neutral grey turns muddy
    // over a refracted backdrop). The active thumb follows suit — an opaque
    // block on solid, a tinted glass piece (the slider-thumb treatment) on
    // glass.
    val onGlass = style !== SolidSurfaceStyle
    val trackTint = if (onGlass) null else colors.surfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(trackShape, SurfaceRole.Card, tint = trackTint))
            .padding(segmentedTogglePadding),
    ) {
        options.forEachIndexed { index, option ->
            val active = index == selectedIndex
            // Same reason as the Filled button: the active thumb's fill can be
            // light (dark themes), so a hardcoded white label would vanish.
            val activeFill = tint ?: colors.primary
            val contentColor = if (active) onColorFor(activeFill) else colors.onSurfaceVariant

            Box(
                modifier = Modifier
                    .weight(1f)
                    .let {
                        when {
                            active && onGlass ->
                                it.then(style.surfaceModifier(thumbShape, SurfaceRole.Selection, tint = activeFill))
                            active -> it.background(activeFill, thumbShape)
                            else -> it
                        }
                    }
                    .clickable { onSelect(index) }
                    .padding(vertical = segmentedTogglePadding),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = option,
                    style = typography.label.copy(color = contentColor, fontWeight = FontWeight.Bold),
                )
            }
        }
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
