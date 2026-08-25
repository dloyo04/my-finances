package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The design's single spacing scale: 4, 8, 12, 16, 24, 32 dp. */
data class BiyuyoSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

val biyuyoSpacing = BiyuyoSpacing()

/**
 * How much room a scrolling surface must leave at its bottom so its last row
 * does not end up under the dock.
 *
 * Deliberately NOT on the six-step scale: it is not a chosen amount of breathing
 * room, it is a measurement of something else — the dock's own height plus the
 * margin it floats at. The dock draws OVER content rather than reserving layout
 * space, so anything that scrolls has to account for it or its final row becomes
 * both unreadable and untappable.
 *
 * Promoted after a second caller needed it: the "Más" sheet already reserved
 * this exact space, and the categories list was about to declare its own copy.
 */
val dockClearance: Dp = 96.dp
