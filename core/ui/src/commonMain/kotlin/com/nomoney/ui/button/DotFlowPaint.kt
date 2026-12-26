package com.nomoney.ui.button

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.nomoney.designsystem.color.NoMoneyColors
import com.nomoney.designsystem.color.NoMoneySemanticColors

/** Public wrappers choose the visual role; only Text remains an unframed action. */
internal enum class ButtonVariant { Filled, Tonal, Destructive, Outlined, Text }

internal data class ButtonPaint(val fill: Color?, val dot: Color?, val content: Color)

/** Dot Flow moves the action hue from the surface into the discrete perimeter. */
internal fun buttonPaint(
    variant: ButtonVariant,
    colors: NoMoneyColors,
    semanticColors: NoMoneySemanticColors,
    tint: Color? = null,
): ButtonPaint = when (variant) {
    ButtonVariant.Filled -> ButtonPaint(colors.background, tint ?: colors.primary, colors.onSurface)
    ButtonVariant.Destructive -> ButtonPaint(colors.background, semanticColors.destructive.fg, colors.onSurface)
    ButtonVariant.Tonal -> ButtonPaint(lerp(colors.background, colors.surface, 0.25f), colors.onSurface3, colors.onSurface)
    ButtonVariant.Outlined -> ButtonPaint(colors.background, colors.onSurface3, colors.onSurface)
    ButtonVariant.Text -> ButtonPaint(null, null, tint ?: colors.onSurface)
}
