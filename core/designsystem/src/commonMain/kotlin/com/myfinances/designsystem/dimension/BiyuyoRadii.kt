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
    /**
     * The small leading tile behind a row or card icon. Promoted from two
     * private per-component constants (EntryRow's 11dp and AccountCard's 10dp,
     * both flagged in their own KDoc as awaiting a second caller): there are
     * now two callers, so it is a token. Unified at 11 — the two values differed
     * by a pixel with no reason on record.
     */
    val iconTile: Dp = 11.dp,
    /**
     * A grouped card on a create or edit form: the entry form's fields card and
     * debt card, and the income source form's separate-context card. Promoted
     * from a private 20 in the source form once the entry form wanted the same
     * radius twice more. Measured from the reference screens at 20, which is
     * neither `accountCard` (18) nor `card` (26), so it is its own step.
     */
    val formCard: Dp = 20.dp,
)

val biyuyoRadii = BiyuyoRadii()
