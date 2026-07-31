package com.myfinances.ui.color

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.onColorDark
import com.myfinances.designsystem.color.onColorLight
import kotlin.math.pow

/**
 * The luminance at which contrast against white equals contrast against black.
 * Solving `1.05 / (L + 0.05) == (L + 0.05) / 0.05` gives `L ≈ 0.179`: above it
 * a dark label wins, below it a light one does.
 */
private const val CROSSOVER_LUMINANCE = 0.179f

/** WCAG 2.1 relative luminance. */
internal fun Color.relativeLuminance(): Float {
    fun channel(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

/**
 * The readable label color for text or an icon drawn on top of [fill] — the
 * `onPrimary` role the design system has no token for yet.
 *
 * A hardcoded white label only works while `primary` stays dark. It cannot in
 * dark themes: there `primary` must be LIGHT to remain readable as a label on
 * a dark background (Outlined/Text/Tonal buttons all use it that way), and
 * white on a light fill measures as low as 1.8:1. No single palette value
 * satisfies both uses, so the label has to adapt to the fill instead.
 *
 * Public rather than `internal`: every button variant in this module already
 * relies on it, and a feature screen painting its own content directly onto
 * `colors.primary` (e.g. an icon inside a brand-filled card) needs the same
 * answer rather than a second, undocumented tint.
 */
fun onColorFor(fill: Color): Color =
    if (fill.relativeLuminance() > CROSSOVER_LUMINANCE) onColorDark else onColorLight
