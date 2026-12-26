package com.nomoney.ui.button

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.nomoney.designsystem.color.NoMoneyColors
import com.nomoney.designsystem.color.NoMoneySemanticColors
import com.nomoney.designsystem.color.onColorLight
import com.nomoney.designsystem.color.darkNoMoneySemanticColors
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.color.relativeLuminance

internal enum class ButtonVariant { Filled, Tonal, Destructive, Outlined, Text }

internal data class ButtonPaint(val fill: Color?, val dot: Color?, val content: Color)

/** Monochrome CTA in both themes; financial direction does not determine action priority. */
fun primaryActionFill(colors: NoMoneyColors): Color = colors.onSurface

@Suppress("UNUSED_PARAMETER") // retain the source-compatible tint/semantic arguments for existing call sites
internal fun buttonPaint(
    variant: ButtonVariant,
    colors: NoMoneyColors,
    semanticColors: NoMoneySemanticColors,
    tint: Color? = null,
    enabled: Boolean = true,
): ButtonPaint {
    if (!enabled) return ButtonPaint(
        if (variant == ButtonVariant.Text) null else colors.surfaceVariant,
        null,
        colors.onSurface3,
    )
    return when (variant) {
        ButtonVariant.Filled -> {
            val fill = primaryActionFill(colors)
            // Light theme uses the inverse charcoal pill; brighten signal red
            // there so the two decorative LEDs are visible on dark gray.
            val signal = if (fill.relativeLuminance() < .2f) darkNoMoneySemanticColors.expense.fg else colors.primary
            ButtonPaint(fill, signal, onColorFor(fill))
        }
        ButtonVariant.Destructive -> ButtonPaint(colors.primary, null, onColorLight)
        ButtonVariant.Tonal, ButtonVariant.Outlined -> ButtonPaint(colors.surfaceVariant, null, colors.onSurface)
        ButtonVariant.Text -> ButtonPaint(null, null, tint ?: colors.onSurface)
    }
}

internal fun pressedButtonFill(paint: ButtonPaint, progress: Float): Color? =
    paint.fill?.let { fill ->
        val toward = if (paint.dot != null && fill.relativeLuminance() < .2f) Color.White else Color.Black
        lerp(fill, toward, 0.08f * progress.coerceIn(0f, 1f))
    }
