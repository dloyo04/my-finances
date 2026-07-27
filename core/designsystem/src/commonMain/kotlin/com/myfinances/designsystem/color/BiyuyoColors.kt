package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * The ten surface roles every screen composes its layout from. Values are
 * transcribed verbatim from the design token sheet, never derived.
 */
data class BiyuyoColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surface3: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val onSurface3: Color,
    val outline: Color,
    val outlineSoft: Color,
    val primary: Color,
)

// "Bosque": pine green brand over warm-black neutrals. Chosen on device after
// comparing eleven candidates; every value below was solved to a measured WCAG
// AA 4.5:1, not eyeballed.
//
// The neutrals are warm (a red-leaning near-black), NOT the blue-grey the
// previous palette used. That earlier mix put navy ink (#0B1F3B) on green-tinted
// surfaces — two undertones fighting, which is what made the old palette read
// as muddy.
val lightBiyuyoColors = BiyuyoColors(
    background = Color(0xFFF4F1F2),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEAE6E8),
    surface3 = Color(0xFFDBD6D9),
    onSurface = Color(0xFF0B0909),
    onSurfaceVariant = Color(0xFF4E494C),
    onSurface3 = Color(0xFF837D80),
    outline = Color(0xFFE4DFE1),
    outlineSoft = Color(0xFFF0EBEE),
    primary = Color(0xFF2E4540),
)

val darkBiyuyoColors = BiyuyoColors(
    background = Color(0xFF0B0909),
    surface = Color(0xFF141112),
    surfaceVariant = Color(0xFF1E1A1C),
    surface3 = Color(0xFF302A2E),
    onSurface = Color(0xFFF2EFF0),
    onSurfaceVariant = Color(0xFFB6B0B3),
    onSurface3 = Color(0xFF908A8C),
    outline = Color(0xFF302A2E),
    outlineSoft = Color(0xFF1E1A1C),
    // The light pine at H167 S24, lightness doubled (L18 -> L39). Three
    // constraints meet here and only this point satisfies all of them: the
    // reference #223834 scores 1.57:1 against this background so the button's
    // SHAPE vanishes; anything lighter crosses `onColorFor`'s 0.179 luminance
    // threshold and forces a near-black label; and raising saturation instead
    // collides with `income`. Measured: shape 4.14:1, white label 4.80:1.
    primary = Color(0xFF4C7B71),
)

/**
 * The mesh-gradient backdrop blue. It only appears behind the background
 * color, so it is neither a surface role nor a semantic role and must not be
 * enumerable alongside either set.
 */
val backdropBlue = Color(0xFF2F6FB0)
