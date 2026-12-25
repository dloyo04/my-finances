package com.nomoney.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Nothing OS geometry radii calibrated from the approved v0.1 mockup:
 * `card` is 28dp (`--radius-card`), inner tiles / grouped form cards are 20dp
 * (`--radius-tile`), and pills / circular dock actions stay capsule-rounded.
 */
data class NoMoneyRadii(
    val input: Dp = 16.dp,
    val pill: Dp = 999.dp,
    val dock: Dp = 999.dp,
    val accountCard: Dp = 20.dp,
    val card: Dp = 28.dp,
    val button: Dp = 24.dp,
    val segment: Dp = 14.dp,
    val iconTile: Dp = 12.dp,
    val formCard: Dp = 20.dp,
)

val nomoneyRadii = NoMoneyRadii()
