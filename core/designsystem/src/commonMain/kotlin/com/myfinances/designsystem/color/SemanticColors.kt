package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * A semantic role's colors. `bg` is nullable rather than a uniform pair
 * because not every role renders as a filled chip: Destructive is an action
 * accent (delete text, or a saturated red button with white text) rather
 * than a pale status container, so it never has a `bg` of its own.
 */
data class SemanticColors(val fg: Color, val bg: Color?)

data class BiyuyoSemanticColors(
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

val lightBiyuyoSemanticColors = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF1F6F54), bg = Color(0xFFDCEEE4)),
    expense = SemanticColors(fg = Color(0xFFE0654F), bg = Color(0xFFFBE6E0)),
    transfer = SemanticColors(fg = Color(0xFF6E96C4), bg = Color(0xFFE6EDF5)),
    adjustment = SemanticColors(fg = Color(0xFFC79118), bg = Color(0xFFF7EFD9)),
    destructive = SemanticColors(fg = Color(0xFFB3241A), bg = null),
)

val darkBiyuyoSemanticColors = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF5FB88A), bg = Color(0xFF173A2D)),
    expense = SemanticColors(fg = Color(0xFFF0987F), bg = Color(0xFF3A211C)),
    transfer = SemanticColors(fg = Color(0xFFB7D0E8), bg = Color(0xFF1F2C38)),
    adjustment = SemanticColors(fg = Color(0xFFE6B44E), bg = Color(0xFF332711)),
    destructive = SemanticColors(fg = Color(0xFFFF6B5A), bg = null),
)
