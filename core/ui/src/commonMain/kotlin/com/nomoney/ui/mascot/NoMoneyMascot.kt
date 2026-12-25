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

/** Default emblem size across Onboarding, Security Gate, and empty states. */
private val defaultMascotSize: Dp = 92.dp

/** Normalized radius of each dot in the hollow-contour $ mark (ratio of emblem box). */
private const val DOLLAR_DOT_RADIUS_RATIO = 0.0176f

/** Normalized radius of each dot in the diagonal Signal Red slash (ratio of emblem box). */
private const val SLASH_DOT_RADIUS_RATIO = 0.0297f

/**
 * Brand expressions retained for call-site compatibility across Onboarding,
 * Settings, Security Gate, and empty states. Rendered with the official
 * NoMoney dot-matrix slashed $ emblem.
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

// Exact normalized coordinates [0..1] for the 78 hollow-contour dot-matrix $ dots.
private val dollarDotCoords: List<Pair<Float, Float>> = listOf(
    0.4998f to 0.0177f,
    0.5546f to 0.0177f,
    0.4456f to 0.0178f,
    0.4455f to 0.0717f,
    0.5543f to 0.0717f,
    0.4459f to 0.125f,
    0.5545f to 0.125f,
    0.3903f to 0.1352f,
    0.6105f to 0.1354f,
    0.3374f to 0.1548f,
    0.6625f to 0.1553f,
    0.291f to 0.187f,
    0.7087f to 0.1871f,
    0.7432f to 0.2317f,
    0.4455f to 0.2323f,
    0.5542f to 0.2323f,
    0.6058f to 0.2492f,
    0.394f to 0.2495f,
    0.7647f to 0.284f,
    0.4459f to 0.2858f,
    0.5545f to 0.2858f,
    0.2349f to 0.2865f,
    0.3558f to 0.2876f,
    0.6446f to 0.2879f,
    0.5542f to 0.3392f,
    0.4456f to 0.3393f,
    0.771f to 0.3394f,
    0.6607f to 0.3395f,
    0.2284f to 0.3398f,
    0.7155f to 0.3398f,
    0.4455f to 0.3928f,
    0.5542f to 0.393f,
    0.2347f to 0.3956f,
    0.5002f to 0.4377f,
    0.5546f to 0.4462f,
    0.2556f to 0.4475f,
    0.6107f to 0.4566f,
    0.6627f to 0.4765f,
    0.2905f to 0.4913f,
    0.7092f to 0.508f,
    0.3368f to 0.5238f,
    0.3903f to 0.5425f,
    0.7442f to 0.5521f,
    0.4456f to 0.5534f,
    0.4996f to 0.5622f,
    0.7654f to 0.6047f,
    0.4459f to 0.6067f,
    0.5545f to 0.6068f,
    0.2296f to 0.66f,
    0.2845f to 0.66f,
    0.7717f to 0.66f,
    0.3392f to 0.6602f,
    0.5544f to 0.6602f,
    0.4457f to 0.6604f,
    0.6447f to 0.7119f,
    0.3559f to 0.7125f,
    0.4456f to 0.7142f,
    0.5541f to 0.7143f,
    0.2356f to 0.7166f,
    0.6055f to 0.7508f,
    0.3942f to 0.7512f,
    0.4455f to 0.768f,
    0.5542f to 0.7681f,
    0.2566f to 0.7683f,
    0.5f to 0.7694f,
    0.709f to 0.8124f,
    0.2912f to 0.8125f,
    0.3372f to 0.8452f,
    0.6628f to 0.8454f,
    0.6105f to 0.8643f,
    0.3904f to 0.8649f,
    0.5541f to 0.8747f,
    0.4456f to 0.8748f,
    0.4456f to 0.9286f,
    0.5541f to 0.9287f,
    0.4459f to 0.9824f,
    0.5f to 0.9824f,
    0.5544f to 0.9824f,
)

// Exact normalized coordinates [0..1] for the 17 diagonal Signal Red slash dots.
private val slashDotCoords: List<Pair<Float, Float>> = listOf(
    0.0969f to 0.0963f,
    0.1472f to 0.1469f,
    0.1977f to 0.1973f,
    0.2481f to 0.2474f,
    0.2977f to 0.2984f,
    0.3482f to 0.3488f,
    0.3988f to 0.3992f,
    0.4494f to 0.4497f,
    0.5004f to 0.5f,
    0.5508f to 0.5507f,
    0.601f to 0.6008f,
    0.6515f to 0.6515f,
    0.7019f to 0.702f,
    0.7522f to 0.7525f,
    0.8025f to 0.8028f,
    0.8527f to 0.8531f,
    0.9034f to 0.9034f,
)

/**
 * Draws the official NoMoney dot-matrix emblem: a hollow-contour dotted $
 * crossed diagonally by 17 Nothing Signal Red dots. Adapts automatically to
 * light and dark themes via [NoMoneyTheme.colors].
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
        val side = minOf(this.size.width, this.size.height)
        val offsetX = (this.size.width - side) / 2f
        val offsetY = (this.size.height - side) / 2f
        val dollarRadius = side * DOLLAR_DOT_RADIUS_RATIO
        val slashRadius = side * SLASH_DOT_RADIUS_RATIO

        for ((nx, ny) in dollarDotCoords) {
            drawCircle(
                color = dollarColor,
                radius = dollarRadius,
                center = Offset(offsetX + nx * side, offsetY + ny * side),
            )
        }

        for ((nx, ny) in slashDotCoords) {
            drawCircle(
                color = slashColor,
                radius = slashRadius,
                center = Offset(offsetX + nx * side, offsetY + ny * side),
            )
        }
    }
}