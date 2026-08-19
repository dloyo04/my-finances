package com.myfinances.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * The bar's own height in a summary block, transcribed from the budget and
 * goal rows: 8. The goal DETAIL screen draws the same block at 14 — the
 * thickest bar in the product — which is why this is a parameter rather than a
 * constant baked in.
 */
private val summaryBarHeight: Dp = 8.dp

/**
 * How a tracked amount is doing against its target.
 *
 * The component takes this rather than deriving it from [ProgressSummary]'s
 * own numbers, because WHERE the thresholds sit is a product rule, not a
 * drawing decision — "90% is a warning" belongs with whoever owns the budget,
 * not with the thing painting the bar.
 */
enum class ProgressStatus {
    /** Comfortably within the target. Paints in the caller's own accent. */
    OnTrack,

    /** Close enough to the target to be worth noticing. */
    Nearing,

    /** Past the target. */
    Exceeded,
}

/**
 * A progress bar with its numbers underneath: what has been used on the left,
 * how far along as a percentage on the right.
 *
 * The block budget rows and goal cards both draw, identically, down to the
 * spacing — one is spend against a limit and the other is saved against a
 * target, but the shape and the arithmetic are the same.
 *
 * **The bar clamps and the percentage does not, deliberately.** A bar that
 * grew past its track would break the layout, and one that stopped at 100%
 * with no other signal would hide the overspend entirely. Showing a full bar
 * beside "128%" is what makes the overshoot legible — so [progress] is passed
 * through as given and only the FILL is coerced.
 */
@Composable
fun ProgressSummary(
    progress: Float,
    status: ProgressStatus,
    usageLabel: String,
    percentLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = summaryBarHeight,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val semanticColors = BiyuyoTheme.semanticColors

    val statusTint = when (status) {
        ProgressStatus.OnTrack -> accent
        ProgressStatus.Nearing -> semanticColors.adjustment.fg
        ProgressStatus.Exceeded -> semanticColors.expense.fg
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        ProgressBar(
            progress = progress,
            tint = statusTint,
            style = style,
            modifier = Modifier.fillMaxWidth().height(barHeight),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            // Baseline, not centre: the two labels are different sizes, and
            // centring them leaves the smaller one floating against the
            // larger's cap height instead of sitting on the same line.
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = usageLabel,
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
            BasicText(
                text = percentLabel,
                style = typography.caption.copy(color = statusTint, fontWeight = FontWeight.Bold),
            )
        }
    }
}
