package com.myfinances.designsystem.background

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.backdropBlue
import kotlin.math.sqrt

/**
 * The mesh gradient's own green stop. Numerically equal to the light theme's
 * `primary`, but kept as a separate constant: the mesh is theme-invariant
 * (the reference screens use the same literal color in both themes), while
 * `primary` changes value in dark mode. Binding the two would recolor the
 * mesh at night.
 */
internal val meshGreen = Color(0xFF1F6F54)

/**
 * The mesh gradient's own coral stop. Numerically equal to the light theme's
 * `expense.fg` semantic color, kept separate for the same reason as
 * [meshGreen]: the semantic role recolors in dark mode, the mesh must not.
 */
internal val meshCoral = Color(0xFFE0654F)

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
 * The three radial stops verified byte-identical across AccountsList,
 * Categorias and Reportes. Theme-invariant: the same literal colors and
 * positions apply in light and dark.
 */
internal val biyuyoMeshStops = listOf(
    MeshStop(color = meshGreen.copy(alpha = 0.24f), centerX = 0.12f, centerY = 0.06f, radiusFraction = 0.42f),
    MeshStop(color = backdropBlue.copy(alpha = 0.20f), centerX = 0.92f, centerY = 0.10f, radiusFraction = 0.42f),
    MeshStop(color = meshCoral.copy(alpha = 0.12f), centerX = 0.55f, centerY = 0.88f, radiusFraction = 0.48f),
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
 * Draws the three-stop mesh gradient behind whatever this modifier is
 * chained onto. Theme-invariant by construction: [biyuyoMeshStops] takes no
 * color-scheme parameter, so this composes the same way in light and dark.
 * Visual-only: no test reaches the rendered output, only the stop table and
 * the farthest-corner math it consumes.
 */
fun Modifier.biyuyoMeshBackground(): Modifier = drawWithCache {
    val brushes = biyuyoMeshStops.map { stop ->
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
