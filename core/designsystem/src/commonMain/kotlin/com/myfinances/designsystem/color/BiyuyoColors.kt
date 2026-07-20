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

val lightBiyuyoColors = BiyuyoColors(
    background = Color(0xFFEEF3F0),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6ECE8),
    surface3 = Color(0xFFD8E2DC),
    onSurface = Color(0xFF0B1F3B),
    onSurfaceVariant = Color(0xFF46586B),
    onSurface3 = Color(0xFF7C8B9A),
    outline = Color(0xFFDCE6E1),
    outlineSoft = Color(0xFFEAF0EC),
    primary = Color(0xFF1F6F54),
)

val darkBiyuyoColors = BiyuyoColors(
    background = Color(0xFF0E1613),
    surface = Color(0xFF16211D),
    surfaceVariant = Color(0xFF1D2A26),
    surface3 = Color(0xFF26332E),
    onSurface = Color(0xFFEAF1EC),
    onSurfaceVariant = Color(0xFFA6B4AE),
    onSurface3 = Color(0xFF7C8B84),
    outline = Color(0xFF27322D),
    outlineSoft = Color(0xFF1E2925),
    primary = Color(0xFF5FB88A),
)

/**
 * The mesh-gradient backdrop blue. It only appears behind the background
 * color, so it is neither a surface role nor a semantic role and must not be
 * enumerable alongside either set.
 */
val backdropBlue = Color(0xFF2F6FB0)
