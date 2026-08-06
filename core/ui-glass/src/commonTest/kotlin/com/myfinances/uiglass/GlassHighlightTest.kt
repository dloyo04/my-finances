package com.myfinances.uiglass

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The edge rim's opacity must come from the theme's `glassBorder` token, and it
 * must arrive as [com.kyant.backdrop.highlight.Highlight]'s own layer alpha.
 *
 * This is tested because the obvious implementation is silently broken. Dimming
 * `HighlightStyle.color` looks correct and does nothing on any shader-capable
 * device: the library sets `paint.color` from the style and then overwrites it
 * with a runtime shader that uploads `color.copy(alpha = 1f)`. The failure is
 * invisible in light mode too, because the rim composites with `BlendMode.Plus`
 * and additive white over a light backdrop barely reads — it only showed up as
 * blinding edges in the dark theme.
 *
 * So: a regression here would not fail a screenshot in light, would not throw,
 * and would only be caught by someone looking at a dark screen. Hence a unit
 * test on the mapping itself.
 */
class GlassHighlightTest {

    @Test
    fun `the rim alpha comes from the border token's alpha`() {
        val border = Color.White.copy(alpha = 0.16f)

        // Asserted against `border.alpha`, not against the `0.16f` literal, and
        // that distinction is load-bearing: `Color` quantizes alpha to 8 bits, so
        // `copy(alpha = 0.16f).alpha` reads back as 0.16078432 (41/255). The
        // contract is "whatever the token carries, unchanged" — comparing to the
        // literal would be testing sRGB packing, not this function.
        assertEquals(border.alpha, highlightFor(border)().alpha)
        assertEquals(0.16f, highlightFor(border)().alpha, absoluteTolerance = 0.005f)
    }

    @Test
    fun `a transparent border disables the highlight`() {
        // A transparent border disables the full-glass highlight without
        // changing highlights produced by visible border tokens.
        assertEquals(0f, highlightFor(Color.Transparent)().alpha)
    }

    @Test
    fun `a light theme border stays strong and a dark one drops to a whisper`() {
        // The shipped tokens: 0.72 light, 0.16 dark. The ratio is the whole
        // point of the fix, so it is pinned rather than the raw numbers alone.
        val light = highlightFor(Color.White.copy(alpha = 0.72f))().alpha
        val dark = highlightFor(Color.White.copy(alpha = 0.16f))().alpha

        assertTrue(light > dark * 4f, "expected light to dwarf dark, got $light vs $dark")
    }

    @Test
    fun `the hue of the border token is irrelevant to the rim`() {
        // Only the alpha is read. The rim's color is the library's additive
        // shader, which no style color can override — encoding that here so
        // nobody "fixes" it later by passing a tinted border and expecting a
        // tinted rim.
        val white = highlightFor(Color.White.copy(alpha = 0.4f))().alpha
        val green = highlightFor(Color(0xFF2E4540).copy(alpha = 0.4f))().alpha

        assertEquals(white, green)
    }

    @Test
    fun `the same highlight instance is reused across invocations of one factory`() {
        // `drawBackdrop` takes a `() -> Highlight` it may call per frame. The
        // factory closes over ONE instance instead of allocating on each call.
        val factory = highlightFor(Color.White.copy(alpha = 0.5f))

        assertTrue(factory() === factory())
    }
}
