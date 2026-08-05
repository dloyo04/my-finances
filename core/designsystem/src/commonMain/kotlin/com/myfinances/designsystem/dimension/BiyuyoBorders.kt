package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A selection ring's stroke width, shared by every control that draws a
 * thick border to mark itself chosen (a currency row, an icon-grid swatch) —
 * thick enough to read as a real selection, not a hairline. Promoted after a
 * second, unrelated caller wanted the same value (AGENTS.md Design Tokens
 * clause 3).
 */
val selectionBorderWidth: Dp = 2.dp
