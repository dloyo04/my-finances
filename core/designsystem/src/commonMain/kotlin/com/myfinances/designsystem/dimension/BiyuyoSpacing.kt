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
