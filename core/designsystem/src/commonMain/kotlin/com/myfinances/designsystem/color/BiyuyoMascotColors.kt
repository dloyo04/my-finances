package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color

/**
 * Biyuyito's own palette, transcribed from `BiyuyoEmotes.dc.html`.
 *
 * THEME-INDEPENDENT on purpose, and that is the whole reason it is a set of
 * its own rather than surface roles. A mascot is a piece of brand artwork: its
 * body stays the same near-white and its ears the same green whether the app
 * is light or dark, exactly as a logo would. Resolving him through the theme
 * would give a dark-mode user a different pig.
 *
 * Tokens rather than literals inside the drawing code for the ordinary reason
 * — a colour in a component cannot be checked and cannot be changed in one
 * place — even though these particular values never vary by theme.
 */
object BiyuyoMascotColors {
    /** The ears, and the brow bar the sunglasses variant wears. */
    val ear: Color = Color(0xFF0C7E58)

    /** The body. Near-white with the faintest green cast, never pure white. */
    val body: Color = Color(0xFFF5FBF7)

    /** The snout, a shade deeper than the body so it reads as a separate form. */
    val snout: Color = Color(0xFFCDE9DA)

    /** Nostrils, brows, and every drawn facial feature that is not the eyes. */
    val feature: Color = Color(0xFF0A5A3D)

    /** The sunglasses, and the eyes on the variants that draw them dark. */
    val eye: Color = Color(0xFF141210)

    /** The eye whites, and the tick inside a badge. */
    val eyeWhite: Color = Color(0xFFFFFFFF)

    /** Sparkles, badges and the shield — the brand green at full strength. */
    val accent: Color = Color(0xFF0E8A5F)

    /** The sweat drop the worried expressions wear. */
    val sweat: Color = Color(0xFF7FD3AD)

    /** The alert badge, for the one expression that reports a real problem. */
    val alert: Color = Color(0xFFC63A2E)

    /** The question badge on the confused expression, and nothing else. */
    val puzzled: Color = Color(0xFFC79118)

    /** The mouth on the broke expression — the only coral in the set. */
    val distress: Color = Color(0xFFFF7A6B)

    /** The heart eyes. */
    val love: Color = Color(0xFFFF6B6B)

    /** The thought dots trailing off the thinking expression. */
    val thought: Color = Color(0xFF8B948C)
}
