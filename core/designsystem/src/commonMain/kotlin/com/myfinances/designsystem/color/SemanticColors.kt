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
    // Income is a YELLOWER, far more saturated green than `primary`'s pine
    // (H142 S72 vs H167 S24 — 24 degrees of hue and 52 points of saturation
    // apart). That gap is what stops a primary button reading as an income
    // indicator; the previous palette used the SAME green for both.
    income = SemanticColors(fg = Color(0xFF147C3B), bg = Color(0xFFDFF3E7)),
    // Coral, not a hard red: an alarm color on every expense is exhausting in
    // an app opened daily. Deepened only as far as AA demanded.
    expense = SemanticColors(fg = Color(0xFFBA412C), bg = Color(0xFFFCE7E1)),
    // Periwinkle — the palette's second brand color, so it earns a real role
    // instead of living only in the backdrop.
    transfer = SemanticColors(fg = Color(0xFF4A4C80), bg = Color(0xFFE4E5F5)),
    adjustment = SemanticColors(fg = Color(0xFF9C5F07), bg = Color(0xFFFAEFD6)),
    destructive = SemanticColors(fg = Color(0xFFB91C1C), bg = null),
)

val darkBiyuyoSemanticColors = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF4ADE80), bg = Color(0xFF123322)),
    expense = SemanticColors(fg = Color(0xFFFCA98F), bg = Color(0xFF3B1F18)),
    transfer = SemanticColors(fg = Color(0xFFB5B9F0), bg = Color(0xFF21223D)),
    adjustment = SemanticColors(fg = Color(0xFFFBBF24), bg = Color(0xFF33260B)),
    destructive = SemanticColors(fg = Color(0xFFF87171), bg = null),
)
