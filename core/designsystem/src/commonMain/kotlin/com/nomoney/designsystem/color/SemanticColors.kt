package com.nomoney.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * A semantic role's colors. `bg` is nullable rather than a uniform pair
 * because not every role renders as a filled chip: Destructive is an action
 * accent (delete text, or a saturated red button with white text) rather
 * than a pale status container, so it never has a `bg` of its own.
 */
data class SemanticColors(val fg: Color, val bg: Color?)

data class NoMoneySemanticColors(
    val income: SemanticColors,
    val expense: SemanticColors,
    val transfer: SemanticColors,
    val adjustment: SemanticColors,
    /**
     * A destructive action accent (delete text, or a saturated red button
     * with white text) — not a pale status container role like [income],
     * [expense], [transfer], or [adjustment]. `bg` is deliberately `null` in
     * both themes: destructive never renders as a filled chip, so there is
     * no container tone to define.
     */
    val destructive: SemanticColors,
)

// Nothing OS semantic roles: zero green or white chips/blocks.
// Green is reserved strictly for income numbers/glyphs (`fg`) over a neutral
// gray surface; expenses carry Nothing Signal Red; transfers and adjustments
// stay monochrome gray.
val lightNoMoneySemanticColors = NoMoneySemanticColors(
    income = SemanticColors(fg = Color(0xFF157A3D), bg = Color(0xFFF7F7F5)),
    expense = SemanticColors(fg = Color(0xFFB9131A), bg = Color(0xFFF3DCDF)),
    transfer = SemanticColors(fg = Color(0xFF2B2D32), bg = Color(0xFFE4E4E0)),
    adjustment = SemanticColors(fg = Color(0xFF555860), bg = Color(0xFFE4E4E0)),
    destructive = SemanticColors(fg = Color(0xFFC8151D), bg = null),
)

val darkNoMoneySemanticColors = NoMoneySemanticColors(
    income = SemanticColors(fg = Color(0xFF42D978), bg = Color(0xFF232528)),
    expense = SemanticColors(fg = Color(0xFFFF646A), bg = Color(0xFF2E1416)),
    transfer = SemanticColors(fg = Color(0xFFD2D4DA), bg = Color(0xFF232528)),
    adjustment = SemanticColors(fg = Color(0xFF9A9DA6), bg = Color(0xFF232528)),
    destructive = SemanticColors(fg = Color(0xFFFF646A), bg = null),
)
