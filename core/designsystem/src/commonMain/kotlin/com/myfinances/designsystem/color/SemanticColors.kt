package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * A semantic role's colors. `bg` is nullable rather than a uniform pair
 * because not every role renders as a filled chip: Adjustment is a
 * system-generated reconciliation marker a user never creates, and the
 * design only ever shows it as an icon and label, never a background fill.
 */
data class SemanticColors(val fg: Color, val bg: Color?)

data class BiyuyoSemanticColors(
    val income: SemanticColors,
    val expense: SemanticColors,
    val transfer: SemanticColors,
    val adjustment: SemanticColors,
)

val lightBiyuyoSemanticColors = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF1F6F54), bg = Color(0xFFDCEEE4)),
    expense = SemanticColors(fg = Color(0xFFE0654F), bg = Color(0xFFFBE6E0)),
    transfer = SemanticColors(fg = Color(0xFF6E96C4), bg = Color(0xFFE6EDF5)),
    adjustment = SemanticColors(fg = Color(0xFFC79118), bg = null),
)

val darkBiyuyoSemanticColors = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF5FB88A), bg = Color(0xFF173A2D)),
    expense = SemanticColors(fg = Color(0xFFF0987F), bg = Color(0xFF3A211C)),
    transfer = SemanticColors(fg = Color(0xFFB7D0E8), bg = Color(0xFF1F2C38)),
    adjustment = SemanticColors(fg = Color(0xFFE6B44E), bg = null),
)
