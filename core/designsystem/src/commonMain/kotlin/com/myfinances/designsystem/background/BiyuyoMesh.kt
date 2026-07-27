package com.myfinances.designsystem.background

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

/**
 * The mesh gradient's own green stop. Numerically equal to the light theme's
 * `primary`, but kept as a separate constant: the mesh is theme-invariant
 * (the reference screens use the same literal color in both themes), while
 * `primary` changes value in dark mode. Binding the two would recolor the
 * mesh at night.
 */
internal val meshGreen = Color(0xFF2E5F52)

/** The lifted pine for the dark canvas. See [biyuyoMeshStops]. */
internal val meshGreenDark = Color(0xFF5F8C80)

/** The palette's periwinkle, saturated past its UI value — see [biyuyoMeshStops]. */
internal val meshPeriwinkle = Color(0xFF7A6FD4)

/** The periwinkle lifted for the dark canvas. */
internal val meshPeriwinkleDark = Color(0xFFA9ADEE)

/**
 * The third stop's depth tone. On a light canvas this is a near-black that
 * reads as a soft shade; on a dark one a near-black is INVISIBLE (measured:
 * colour distance 2.9 against the dark background at this alpha), so the dark
 * variant is a purple-cast charcoal that still registers as depth.
 */
internal val meshDepth = Color(0xFF1A1518)

/** See [meshDepth]. */
internal val meshDepthDark = Color(0xFF3A3550)

/**
 * One radial-gradient stop of the mesh background. [centerX] and [centerY]
 * are fractions of the draw area's width and height. [radiusFraction] is a
 * fraction of the farthest-corner distance from that center — matching CSS
 * `radial-gradient`'s default `farthest-corner` sizing — never a fraction of
 * width or height alone.
 */
internal data class MeshStop(
    val color: Color,
    val centerX: Float,
    val centerY: Float,
    val radiusFraction: Float,
)

/**
 * The mesh's terminal color for this stop: the start color at zero alpha,
 * never `Color.Transparent`. `Color.Transparent` is transparent black, and
 * Compose's non-premultiplied gradient interpolation drags the ramp toward
 * grey as it approaches that endpoint.
 */
internal val MeshStop.endColor: Color
    get() = color.copy(alpha = 0f)

/**
 * The three radial stops, in the geometry verified byte-identical across
 * AccountsList, Categorias and Reportes.
 *
 * THEME-AWARE, unlike the first version of this file. The stops composite at
 * fixed low alphas (0.24 / 0.20 / 0.12), so a stop is only perceptible if it
 * contrasts with the background UNDER it — and the two themes sit at opposite
 * ends of the luminance range. Measured on the previous single trio, the third
 * stop landed at a colour distance of 2.9 from the dark background: the screen
 * was painting three blobs and rendering two.
 */
internal fun biyuyoMeshStops(darkTheme: Boolean): List<MeshStop> = listOf(
    MeshStop(
        color = (if (darkTheme) meshGreenDark else meshGreen).copy(alpha = 0.24f),
        centerX = 0.12f,
        centerY = 0.06f,
        radiusFraction = 0.42f,
    ),
    MeshStop(
        color = (if (darkTheme) meshPeriwinkleDark else meshPeriwinkle).copy(alpha = 0.20f),
        centerX = 0.92f,
        centerY = 0.10f,
        radiusFraction = 0.42f,
    ),
    MeshStop(
        color = (if (darkTheme) meshDepthDark else meshDepth).copy(alpha = 0.12f),
        centerX = 0.55f,
        centerY = 0.88f,
        radiusFraction = 0.48f,
    ),
)

/**
 * The farthest distance from ([centerX], [centerY]) to any of the four
 * corners of a [width] x [height] rect. This is CSS `radial-gradient`'s
 * default `farthest-corner` sizing, computed directly rather than
 * approximated from width or height alone.
 */
internal fun farthestCornerDistance(width: Float, height: Float, centerX: Float, centerY: Float): Float {
    val corners = listOf(
        Offset(0f, 0f),
        Offset(width, 0f),
        Offset(0f, height),
        Offset(width, height),
    )
    return corners.maxOf { corner ->
        val dx = corner.x - centerX
        val dy = corner.y - centerY
        sqrt(dx * dx + dy * dy)
    }
}

/**
 * Draws the three-stop mesh gradient behind whatever this modifier is chained
 * onto. [darkTheme] selects the stop trio — see [biyuyoMeshStops] for why one
 * trio cannot serve both themes.
 * Visual-only: no test reaches the rendered output, only the stop table and
 * the farthest-corner math it consumes.
 */
fun Modifier.biyuyoMeshBackground(darkTheme: Boolean): Modifier = drawWithCache {
    val brushes = biyuyoMeshStops(darkTheme).map { stop ->
        val center = Offset(stop.centerX * size.width, stop.centerY * size.height)
        val radius = stop.radiusFraction * farthestCornerDistance(size.width, size.height, center.x, center.y)
        Brush.radialGradient(
            colors = listOf(stop.color, stop.endColor),
            center = center,
            // Guards the first composition frame, where layout size can still be zero.
            radius = radius.coerceAtLeast(1f),
        )
    }
    onDrawBehind {
        brushes.forEach { brush -> drawRect(brush = brush) }
    }
}
