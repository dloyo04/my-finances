package com.myfinances.designsystem.dimension

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Icon sizes with a SECOND real caller — promoted the same way [BiyuyoRadii]'s
 * `iconTile` was: two private constants wanting the same value is a token
 * nobody has named yet, and leaving them private duplicates the drift risk
 * that promotion exists to remove.
 *
 * Not a full icon-size scale: most icon sizes in this kit (e.g.
 * `core/ui`'s `BiyuyoIcon` own default) are still single-caller calibrations,
 * because the token sheet pins no icon scale at all. These two are simply the
 * ones that have already crossed the second-caller threshold; a value stays a
 * private, why-documented constant until it does.
 */
val smallGlyphIconSize: Dp = 22.dp

/** See [smallGlyphIconSize]. A step's own header icon (Wallet, SealPercent, …). */
val stepHeaderIconSize: Dp = 33.dp
