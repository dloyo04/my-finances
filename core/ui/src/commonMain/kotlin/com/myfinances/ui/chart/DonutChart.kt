package com.myfinances.ui.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import kotlin.math.roundToInt
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/** The ring's diameter. A calibration, not a token: no token sheet size fits a chart. */
private val donutSize = 120.dp

/** The ring's stroke width — thick enough to read as a donut, not a hairline circle. */
private val donutStrokeWidth = 16.dp

/**
 * Donut charts conventionally start their first wedge at 12 o'clock, not at
 * [androidx.compose.ui.graphics.drawscope.DrawScope.drawArc]'s own 3-o'clock
 * zero-angle default.
 */
private const val donutStartAngle = -90f
private const val fullSweepDegrees = 360f

/** The legend's color swatch — small enough to read as a key, not a second chart. */
private val donutLegendSwatchSize = 12.dp

/**
 * Exposed only so [DonutChart]'s own behavior test can locate a legend row
 * without depending on its rendered text — `internal` visibility reaches the
 * `androidHostTest` source set of this same Gradle module, same friend-module
 * access [com.myfinances.ui.button.buttonPaint] already relies on.
 */
internal const val donutLegendRowTestTag = "DonutChartLegendRow"

/**
 * One wedge of a [DonutChart]. [value] only needs to be proportional to the
 * other slices in the same list — the chart normalizes internally via
 * [donutSharePercent], so a caller may pass raw money amounts, percentages
 * that already sum to 100, or any other consistent unit. [color] and [label]
 * are caller-supplied, same "caller decides, component only lays out" split
 * as [com.myfinances.ui.entry.EntryRow.iconContainerColor] — this component
 * never picks a category color (or an "Otros" color) itself.
 */
data class DonutSlice(
    val value: Float,
    val color: Color,
    val label: String,
)

/**
 * Each slice's share of [total], rounded to the nearest whole percent. A free
 * function rather than a [DonutSlice] method so the pure share math stays
 * testable (`commonTest`) without a Composable host. A non-positive [total]
 * returns 0 instead of dividing by zero — a defensive floor, since a caller
 * passing an empty or all-zero breakdown is expected to render an empty
 * [DonutChart] instead, not a NaN percent.
 */
internal fun donutSharePercent(value: Float, total: Float): Int =
    if (total <= 0f) 0 else (value / total * 100f).roundToInt()

/**
 * A tier-neutral donut/ring chart: an animated Canvas ring plus a mandatory
 * name+percent legend underneath — never color alone, per the design's
 * "nunca solo color" rule (`myfinances-money`/`biyuyo-design-tokens`). There
 * is deliberately no `style: SurfaceStyle` parameter: like
 * [com.myfinances.ui.entry.EntryRow], it draws arcs and text, not a panel, so
 * it has no glass/solid tier of its own — the screen's own card wraps it.
 *
 * [slices] renders empty as an empty ring with no legend rows at all, rather
 * than a placeholder wedge — a caller with zero data (e.g. a fresh ledger)
 * decides its own empty-state copy elsewhere; this component never invents
 * one.
 *
 * The ring's sweep animates from 0 to its resolved angle via an [Animatable]
 * driven by [BiyuyoTheme.motion]'s `standard` duration and `enter` easing —
 * an entrance, so `enter` applies per `biyuyo-motion`. Keying the
 * `LaunchedEffect` on [slices] restarts the sweep cleanly from 0 whenever the
 * data changes, instead of leaving a stale animation mid-flight.
 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    center: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val motion = BiyuyoTheme.motion
    val swatchShape = BiyuyoTheme.shapes.pill

    val total = remember(slices) { slices.sumOf { it.value.toDouble() }.toFloat() }

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = motion.standard, easing = motion.enter),
        )
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier.size(donutSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (total > 0f) {
                    val strokeWidthPx = donutStrokeWidth.toPx()
                    var startAngle = donutStartAngle
                    slices.forEach { slice ->
                        val resolvedSweep = (slice.value / total) * fullSweepDegrees
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = resolvedSweep * sweepProgress.value,
                            useCenter = false,
                            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt),
                        )
                        startAngle += resolvedSweep
                    }
                }
            }
            center()
        }

        if (slices.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                slices.forEach { slice ->
                    val percent = donutSharePercent(slice.value, total)
                    Row(
                        modifier = Modifier.testTag(donutLegendRowTestTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(donutLegendSwatchSize)
                                .background(slice.color, swatchShape),
                        )
                        BasicText(text = slice.label, style = typography.caption)
                        BasicText(
                            text = "$percent%",
                            style = typography.caption.copy(color = colors.onSurface3),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun DonutChartLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        DonutChart(slices = sampleDonutSlices())
    }
}

@Preview
@Composable
private fun DonutChartDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        DonutChart(slices = sampleDonutSlices())
    }
}

@Preview
@Composable
private fun DonutChartEmptyPreview() {
    BiyuyoTheme(darkTheme = false) {
        DonutChart(slices = emptyList())
    }
}

/**
 * The design's own worked example (D-C): 5 named categories at
 * [BiyuyoTheme.categoryPalette]'s cap, plus one "Otros" bucket painted
 * `colors.onSurface3` — never a 6th palette hue.
 */
@Composable
private fun sampleDonutSlices(): List<DonutSlice> {
    val palette = BiyuyoTheme.categoryPalette
    return listOf(
        DonutSlice(value = 35f, color = palette[0], label = "Comida"),
        DonutSlice(value = 25f, color = palette[1], label = "Transporte"),
        DonutSlice(value = 15f, color = palette[2], label = "Ocio"),
        DonutSlice(value = 15f, color = palette[3], label = "Servicios"),
        DonutSlice(value = 5f, color = palette[4], label = "Salud"),
        DonutSlice(value = 5f, color = BiyuyoTheme.colors.onSurface3, label = "Otros"),
    )
}
