package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Minimum interactive target shared by controls whose visual footprint is
 * intentionally smaller. The outer hit area uses this token while the inner
 * glyph, switch track, or swatch keeps its reference-calibrated dimensions.
 */
val minimumTouchTargetSize: Dp = 48.dp

/**
 * Shared icon size promoted after a second caller needed the same value.
 * Other icon sizes remain local calibrations until they cross that threshold.
 */
val smallGlyphIconSize: Dp = 22.dp

/** A step's own header icon (Wallet, SealPercent, …) — the hand-off cards' one icon tile. */
val stepHeaderIconSize: Dp = 33.dp
