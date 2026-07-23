package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * `card` is 26, not the token sheet's ambiguous 20-26 range: the Dashboard
 * screen renders its card with a 26px border radius, and the screen wins
 * over the token sheet whenever the two disagree.
 */
data class BiyuyoRadii(
    val input: Dp = 14.dp,
    val pill: Dp = 999.dp,
    val dock: Dp = 24.dp,
    val accountCard: Dp = 18.dp,
    val card: Dp = 26.dp,
    val button: Dp = 16.dp,
    val segment: Dp = 10.dp,
)

val biyuyoRadii = BiyuyoRadii()
