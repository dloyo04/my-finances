package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * The four glass-surface color tokens the translucent surface tier composes
 * from (closes D16). `glass`/`glassBorder` back Card and Dock; Modal uses a
 * distinct `glassModal`/`glassModalBorder` pair rather than a lighter or
 * darker variant of the default, because a modal sits above other surfaces
 * and needs its own separation from the backdrop.
 */
data class BiyuyoGlassColors(
    val glass: Color,
    val glassBorder: Color,
    val glassModal: Color,
    val glassModalBorder: Color,
)

val lightBiyuyoGlassColors = BiyuyoGlassColors(
    glass = Color.White.copy(alpha = 0.42f),
    glassBorder = Color.White.copy(alpha = 0.72f),
    glassModal = Color.White.copy(alpha = 0.62f),
    glassModalBorder = Color.White.copy(alpha = 0.85f),
)

val darkBiyuyoGlassColors = BiyuyoGlassColors(
    glass = Color.White.copy(alpha = 0.09f),
    glassBorder = Color.White.copy(alpha = 0.16f),
    // Numerically equal to darkBiyuyoColors.surface (#16211D), kept as its
    // own literal for the same reason meshGreen/meshCoral are separate from
    // primary/expense.fg: this token is Modal's own intent, not a reference
    // that would recolor if the surface token changes.
    glassModal = Color(red = 22, green = 33, blue = 29).copy(alpha = 0.55f),
    glassModalBorder = Color.White.copy(alpha = 0.14f),
)
