package com.myfinances.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

private val progressBarHeight = 8.dp

/**
 * A pill-shaped progress track (e.g. goal or budget completion). [tint] is
 * required, not defaulted: the design source never renders this bar as a
 * neutral shape — it is always a semantic accent (income green for a
 * savings goal, expense red for an exceeded budget) chosen by the caller.
 *
 * [progress] is coerced into `0f..1f` before it drives the fill width, so an
 * out-of-range value (e.g. an exceeded budget above 100%) never crashes or
 * overflows the track — the caller signals "exceeded" through [trackTint],
 * not by letting the fill run past the track's own bounds.
 *
 * [trackTint] overrides the track's neutral fill (e.g. a pale semantic
 * background for an exceeded budget). `null` (the default) resolves per tier:
 * [SolidSurfaceStyle] falls back to
 * [com.myfinances.designsystem.BiyuyoTheme.colors]' `surfaceVariant`, while a
 * glass tier leaves the track clear. Same "neutral unless the caller opts in"
 * contract as [com.myfinances.ui.chip.Chip]'s unselected fill.
 *
 * The fill itself is drawn directly with [Modifier.background], not routed
 * through [style]: it is a flat semantic accent on top of the track, never a
 * decorative panel of its own, so it has no glass/solid tier to switch.
 *
 * [style] follows the ambient [com.myfinances.designsystem.LocalSurfaceStyle],
 * like [com.myfinances.ui.chip.Chip] and [com.myfinances.ui.badge.StatusBadge].
 * The bar stays readable on glass because the metric is carried by the colored
 * fill, not by the contrast between track and backdrop.
 */
@Composable
fun ProgressBar(
    progress: Float,
    tint: Color,
    trackTint: Color? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val shape = BiyuyoTheme.shapes.pill
    val clampedProgress = progress.coerceIn(0f, 1f)
    // On the solid tier an untinted track falls back to the neutral
    // surfaceVariant fill; on glass it stays a CLEAR pill — hue-tinting the
    // neutral grey over a refracted backdrop reads as a muddy smear, and the
    // colored fill bar alone carries the metric.
    val trackFallback = if (style === SolidSurfaceStyle) colors.surfaceVariant else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(progressBarHeight)
            .then(style.surfaceModifier(shape, SurfaceRole.Card, tint = trackTint ?: trackFallback)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clampedProgress)
                .height(progressBarHeight)
                .background(tint, shape),
        )
    }
}

@Preview
@Composable
private fun ProgressBarIncomeGoalLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        ProgressBar(progress = 0.64f, tint = BiyuyoTheme.semanticColors.income.fg)
    }
}

@Preview
@Composable
private fun ProgressBarExceededExpenseLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        ProgressBar(
            progress = 1.0f,
            tint = BiyuyoTheme.semanticColors.expense.fg,
            trackTint = BiyuyoTheme.semanticColors.expense.bg,
        )
    }
}

@Preview
@Composable
private fun ProgressBarIncomeGoalDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        ProgressBar(progress = 0.64f, tint = BiyuyoTheme.semanticColors.income.fg)
    }
}

@Preview
@Composable
private fun ProgressBarExceededExpenseDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        ProgressBar(
            progress = 1.0f,
            tint = BiyuyoTheme.semanticColors.expense.fg,
            trackTint = BiyuyoTheme.semanticColors.expense.bg,
        )
    }
}

/**
 * Proves `style` actually switches the track's fill tier, mirroring
 * `ChipGlassStyledPreview` in [com.myfinances.ui.chip.Chip].
 */
@Preview
@Composable
private fun ProgressBarGlassStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        ProgressBar(
            progress = 0.5f,
            tint = BiyuyoTheme.colors.primary,
            style = BiyuyoTheme.surfaceStyle,
        )
    }
}
