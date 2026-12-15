package com.nomoney.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme

private val defaultMascotSize: Dp = 92.dp

/**
 * Brand expressions retained for call-site compatibility across Onboarding,
 * Settings, and empty states. Rendered with the NoMoney dot-matrix slashed `$` emblem.
 */
enum class NoMoneyEmote {
    Greeting,
    Saved,
    Achieved,
    Watchful,
    OverLimit,
    Broke,
    Confused,
    Curious,
    Resting,
    Safe,
    Delighted,
    Thinking,
}

// Dot-matrix `$` coordinates normalized on a 13x15 grid (cols 0..12, rows 0..14)
private val dollarDotCoords: List<Pair<Float, Float>> = listOf(
    // Top stem
    5f to 0.5f, 6f to 0.5f, 7f to 0.5f,
    5f to 1.5f, 7f to 1.5f,
    // Upper S curve
    4f to 2.5f, 5f to 2.5f, 6f to 2.5f, 7f to 2.5f, 8f to 2.5f,
    3f to 3.4f, 5f to 3.5f, 7f to 3.5f, 9f to 3.4f,
    2.2f to 4.5f, 5f to 4.5f, 7f to 4.5f, 9.8f to 4.5f,
    2.2f to 5.6f, 5f to 5.6f, 7f to 5.6f, 9.8f to 5.6f,
    // Middle bar
    3.2f to 6.7f, 4.3f to 6.8f, 5.4f to 6.9f, 6.6f to 7.1f, 7.7f to 7.2f, 8.8f to 7.4f,
    // Lower S curve
    9.8f to 8.4f, 5f to 8.4f, 7f to 8.4f,
    2.2f to 9.5f, 5f to 9.5f, 7f to 9.5f, 9.8f to 9.5f,
    2.4f to 10.6f, 5f to 10.6f, 7f to 10.6f, 9.5f to 10.6f,
    3.4f to 11.6f, 5f to 11.6f, 7f to 11.6f, 8.6f to 11.6f,
    4.3f to 12.4f, 5.4f to 12.4f, 6.6f to 12.4f, 7.7f to 12.4f,
    // Bottom stem
    5f to 13.4f, 7f to 13.4f,
    5f to 14.3f, 6f to 14.3f, 7f to 14.3f,
)

/**
 * Draws the official NoMoney dot-matrix emblem: a monochrome dotted `$` crossed
 * diagonally by Nothing Signal Red dots. Adapts automatically to light/dark themes.
 */
@Composable
fun NoMoneyMascot(
    emote: NoMoneyEmote,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = defaultMascotSize,
) {
    val dollarColor = NoMoneyTheme.colors.onSurface
    val slashColor = NoMoneyTheme.colors.primary

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val unit = minOf(this.size.width / 13f, this.size.height / 15f)
        val offsetX = (this.size.width - unit * 13f) / 2f
        val offsetY = (this.size.height - unit * 15f) / 2f
        val dotRadius = unit * 0.34f
        val slashRadius = unit * 0.42f

        // 1. Monochrome dot-matrix `$`
        for ((cx, cy) in dollarDotCoords) {
            drawCircle(
                color = dollarColor,
                radius = dotRadius,
                center = Offset(offsetX + (cx + 0.5f) * unit, offsetY + cy * unit),
            )
        }

        // 2. Bold Nothing Signal Red diagonal dot slash (15 dots top-left -> bottom-right)
        val slashCount = 15
        val startX = 0.8f
        val startY = 1.6f
        val endX = 12.2f
        val endY = 13.4f
        for (i in 0 until slashCount) {
            val t = i.toFloat() / (slashCount - 1).toFloat()
            val x = startX + (endX - startX) * t
            val y = startY + (endY - startY) * t
            drawCircle(
                color = slashColor,
                radius = slashRadius,
                center = Offset(offsetX + x * unit, offsetY + y * unit),
            )
        }
    }
}
