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
 *
 * Clause 3 is not in play here, and the distinction is worth stating because
 * the numbers invite the opposite reading. That clause promotes a PRIVATE
 * constant once a second caller wants it, so that one value has one name.
 * These are already two named tokens, each derived from a different parent
 * dimension; they agree at 19 today by arithmetic, not by intent. Collapsing
 * them would not remove a duplicate, it would invent a coupling — and the next
 * time a tile or a leader column moves, whichever one did not move would move
 * with it.
 */
val collapseCaretIconSize: Dp = 19.dp

/**
 * The glyph in a list row's trailing action (archive, restore), one step down
 * from the row's own swatch tile so the action never competes with it.
 *
 * Promoted when a second list screen wanted the same value (AGENTS.md Design
 * Tokens clause 3). It is tied to the row tile it sits beside: if that tile
 * changes size, this should be re-measured with it.
 */
val rowActionIconSize: Dp = 17.dp

/**
 * A glyph that stands alone as a bar's action — the close cross on an edit
 * form's top bar, the shell's own centre affordance.
 *
 * Bigger than [smallGlyphIconSize] because nothing else marks it: these have
 * no tile, no fill and no label, so the glyph itself is the whole target.
 *
 * A token because a second call site wanted the same number, which is what
 * clause 3 names. The two roles are not identical — one exits a form, the
 * other opens the shell's action — but they are the same KIND of thing at the
 * same size, and two private copies of one number is a token nobody has named
 * yet.
 */
val barActionIconSize: Dp = 26.dp
