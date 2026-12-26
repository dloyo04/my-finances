package com.nomoney.ui.button

import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Rest spacing and dot radii calibrated against the approved Dot Flow button preview. */
private val restPitch = 13.dp
private val primaryDotRadius = 1.7.dp
private val secondaryDotRadius = 1.45.dp
private val dotInset = 3.dp

internal fun Modifier.dotFlow(
    shape: Shape,
    background: Color,
    accent: Color,
    ink: Color,
    secondary: Boolean,
    enabled: Boolean,
    progress: State<Float>,
): Modifier = drawWithCache {
    val inset = dotInset.toPx()
    val innerSize = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f))
    if (innerSize.width <= 0f || innerSize.height <= 0f) {
        onDrawWithContent { drawContent() }
    } else {
        val contour = Path().apply {
            addOutline(shape.createOutline(innerSize, layoutDirection, this@drawWithCache))
        }
        val surface = Path().apply {
            addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache))
        }
        val measure = PathMeasure().apply { setPath(contour, forceClosed = true) }
        val length = measure.length
        val count = if (length.isFinite()) (length / restPitch.toPx()).roundToInt().coerceAtLeast(1) else 1
        val radius = (if (secondary) secondaryDotRadius else primaryDotRadius).toPx()
        val origin = Offset(inset, inset)
        onDrawWithContent {
            val p = if (enabled) progress.value.coerceIn(0f, 1f) else 0f
            if (p > 0f) drawPath(surface, lerp(background, accent, 0.13f * p))
            drawContent()
            if (length > 0f && length.isFinite()) {
                val color = lerp(accent, ink, 0.30f * p)
                val oldRadius = radius * (1f - 0.24f * p)
                val insertedAlpha = dotFlowInsertedAlpha(p)
                for (index in 0 until count) {
                    val current = measure.getPosition(length * dotFlowFraction(index, count, p, inserted = false))
                    drawCircle(color, oldRadius, current + origin)
                    if (insertedAlpha > 0f) {
                        val added = measure.getPosition(length * dotFlowFraction(index, count, p, inserted = true))
                        drawCircle(color.copy(alpha = color.alpha * insertedAlpha), radius * 0.76f * p, added + origin)
                    }
                }
            }
        }
    }
}
