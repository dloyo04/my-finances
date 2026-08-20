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

/**
 * A compact control's own glyph size — smaller than [smallGlyphIconSize] for
 * rows where the icon sits inside an already-tight control (a +/- stepper
 * button, a small selection checkmark). Promoted after a second, unrelated
 * caller wanted the same value (AGENTS.md Design Tokens clause 3).
 */
val compactGlyphIconSize: Dp = 18.dp

/**
 * A read-only info row's own icon tile — the square swatch a leading icon
 * sits inside on a glass info row. Shared by every such row (an onboarding
 * summary field, a collapsed picker header, a toggle row).
 */
val infoRowIconTileSize: Dp = 36.dp

/** The glyph inside [infoRowIconTileSize], sized to sit centered within it. */
val infoRowIconSize: Dp = 19.dp

/**
 * A selectable grid cell's own icon size — an account-type card, an
 * icon-grid swatch. Promoted after a second, unrelated caller wanted the
 * same value (AGENTS.md Design Tokens clause 3).
 */
val selectionGridIconSize: Dp = 20.dp

/**
 * A screen-level empty-state placeholder glyph — shared by every ledger list
 * screen (Dashboard's "no entries yet" state, Movimientos' "no entries yet"
 * state). Promoted after a second caller wanted the same value (AGENTS.md
 * Design Tokens clause 3).
 */
val emptyStateIconSize: Dp = 48.dp

/**
 * The caret that opens and closes a collapsible group. Shares a value with
 * [infoRowIconSize] but not a role: that one is sized to sit centered inside a
 * 36 tile, while this one is measured against the 18 leader column the category
 * tree reserves for it. Tying them together would move the caret whenever an
 * info row's tile changed.
 */
val collapseCaretIconSize: Dp = 19.dp
