package com.nomoney.designsystem.dimension

/**
 * Opacities the design system names.
 *
 * Not a dimension in the `dp` sense, but it lives beside [NoMoneySpacing] and
 * [NoMoneyRadii] for the same reason they do: it is a scalar the whole kit
 * agrees on, and a second copy of it at a call site is a token nobody has
 * named yet.
 */
object NoMoneyOpacity {

    /**
     * The disabled-state fade, applied uniformly to fill, border, knob and
     * label wherever a control can be switched off.
     *
     * 0.55 rather than the classic 0.4: over a glass surface on a busy
     * backdrop a 0.4 fade makes the control VANISH instead of reading as
     * disabled, and a control the user cannot find is worse than one they
     * cannot press.
     *
     * Promoted out of `NoMoneyButton`'s private constant when the switch became
     * the second control that needed it — the design rules' own "two copies of
     * one number" clause.
     */
    const val disabled = 0.55f
}
