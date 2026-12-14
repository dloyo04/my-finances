package com.myfinances.designsystem.background

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors

/**
 * Pure parameters describing the Nothing dot-matrix canvas background.
 * Kept separate from the drawing modifier so geometry and palette invariants
 * remain host-testable without a Compose runtime.
 */
internal data class NothingDotMatrixSpec(
    val background: Color,
    val dotColor: Color,
    val spacing: Dp,
    val dotRadius: Dp,
)

/** Calibrated from the approved Nothing OS mockup (14px pitch, 1.25px radius). */
private val dotMatrixSpacing: Dp = 14.dp
private val dotMatrixRadius: Dp = 1.25.dp

/** Subtle dot opacity in OLED dark mode (`rgba(210, 212, 218, 0.085)`). */
private val darkDotColor: Color = Color(0xFFD2D4DA).copy(alpha = 0.085f)

/** Subtle dot opacity in crisp light mode (`rgba(38, 40, 44, 0.09)`). */
private val lightDotColor: Color = Color(0xFF26282C).copy(alpha = 0.09f)

internal fun nothingDotMatrixSpec(darkTheme: Boolean): NothingDotMatrixSpec =
    if (darkTheme) {
        NothingDotMatrixSpec(
            background = darkBiyuyoColors.background,
            dotColor = darkDotColor,
            spacing = dotMatrixSpacing,
            dotRadius = dotMatrixRadius,
        )
    } else {
        NothingDotMatrixSpec(
            background = lightBiyuyoColors.background,
            dotColor = lightDotColor,
            spacing = dotMatrixSpacing,
            dotRadius = dotMatrixRadius,
        )
    }

/**
 * Paints the opaque Nothing canvas background followed by the subtle dot-matrix
 * grid across the entire surface. Uses [drawWithCache] so pixel metrics are
 * resolved once per size/density change with zero shader overhead.
 */
fun Modifier.nothingDotMatrixBackground(darkTheme: Boolean): Modifier = drawWithCache {
    val spec = nothingDotMatrixSpec(darkTheme)
    val stepPx = spec.spacing.toPx().coerceAtLeast(1f)
    val radiusPx = spec.dotRadius.toPx()
    val halfStep = stepPx / 2f

    onDrawBehind {
        drawRect(color = spec.background)
        var y = halfStep
        while (y < size.height) {
            var x = halfStep
            while (x < size.width) {
                drawCircle(
                    color = spec.dotColor,
                    radius = radiusPx,
                    center = Offset(x, y),
                )
                x += stepPx
            }
            y += stepPx
        }
    }
}
