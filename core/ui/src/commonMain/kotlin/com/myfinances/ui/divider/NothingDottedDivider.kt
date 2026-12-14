package com.myfinances.ui.divider

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme

/** Calibrated circular dot pitch matching the Nothing OS widget dividers (`6dp` repeat). */
private val dottedDividerPitch: Dp = 6.dp

/** Calibrated circular dot radius matching the Nothing OS widget dividers (`4px @ xxhdpi`). */
private val dottedDividerRadius: Dp = 0.75.dp

/** Subtle alpha applied when no explicit tint is supplied. */
private const val DEFAULT_DOTTED_DIVIDER_ALPHA = 0.42f

/**
 * Horizontal Nothing OS dotted hairline composed of true circular dots rather than
 * continuous Material strokes. Reused across screens so in-app surfaces match the
 * home-screen widgets 1:1.
 */
@Composable
fun NothingDottedHorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = BiyuyoTheme.colors.onSurfaceVariant.copy(alpha = DEFAULT_DOTTED_DIVIDER_ALPHA),
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val pitchPx = dottedDividerPitch.toPx().coerceAtLeast(1f)
        val radiusPx = dottedDividerRadius.toPx()
        val cy = size.height / 2f
        var x = pitchPx / 2f
        while (x < size.width) {
            drawCircle(
                color = color,
                radius = radiusPx,
                center = Offset(x, cy),
            )
            x += pitchPx
        }
    }
}

/**
 * Vertical Nothing OS dotted axis composed of true circular dots, matching the
 * vertical axis used in the Nothing OS Converter widget.
 */
@Composable
fun NothingDottedVerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = BiyuyoTheme.colors.onSurfaceVariant.copy(alpha = DEFAULT_DOTTED_DIVIDER_ALPHA),
) {
    Canvas(
        modifier = modifier
            .fillMaxHeight()
            .width(2.dp),
    ) {
        val pitchPx = dottedDividerPitch.toPx().coerceAtLeast(1f)
        val radiusPx = dottedDividerRadius.toPx()
        val cx = size.width / 2f
        var y = pitchPx / 2f
        while (y < size.height) {
            drawCircle(
                color = color,
                radius = radiusPx,
                center = Offset(cx, y),
            )
            y += pitchPx
        }
    }
}
