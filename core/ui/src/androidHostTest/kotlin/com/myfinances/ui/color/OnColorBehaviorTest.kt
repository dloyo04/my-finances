package com.myfinances.ui.color

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [onColorFor] is a pure function with a measured threshold, so it is tested
 * directly rather than through a component: every caller (button, chip,
 * segmented toggle) only forwards its result, and a wrong answer here shows up
 * as unreadable text in three places at once.
 *
 * No Robolectric — [Color] arithmetic needs no Android runtime.
 */
class OnColorBehaviorTest {

    private val nearBlack = Color(0xFF111111)

    @Test
    fun `picks a light label on the light theme's dark pine primary`() {
        assertEquals(Color.White, onColorFor(Color(0xFF2E4540)))
    }

    @Test
    fun `picks a light label on the dark theme's lighter pine primary`() {
        assertEquals(Color.White, onColorFor(Color(0xFF4C7B71)))
    }

    @Test
    fun `picks a dark label on the periwinkle transfer accent`() {
        // The bug this function exists to prevent: periwinkle is light enough
        // that a hardcoded white label measured 1.8:1 against it.
        assertEquals(nearBlack, onColorFor(Color(0xFFB5B9F0)))
    }

    @Test
    fun `picks a dark label on the dark theme's bright income green`() {
        assertEquals(nearBlack, onColorFor(Color(0xFF4ADE80)))
    }

    @Test
    fun `picks opposite labels for the two extremes`() {
        assertEquals(nearBlack, onColorFor(Color.White))
        assertEquals(Color.White, onColorFor(Color.Black))
    }

    @Test
    fun `the dark primary sits just below the crossover`() {
        // Pinned deliberately. `#4C7B71` measures 0.169 against a 0.179
        // crossover — a 0.010 margin. Any palette tweak that raises the dark
        // primary's luminance past the threshold silently flips every Filled
        // button's label from white to near-black, which is exactly how an
        // earlier attempt at this color went wrong. If this assertion starts
        // failing, the label color changed: re-measure, do not just widen it.
        val luminance = Color(0xFF4C7B71).relativeLuminance()

        assertTrue(luminance < 0.179f, "expected below the crossover, was $luminance")
        assertTrue(abs(0.179f - luminance) < 0.02f, "expected a thin margin, was $luminance")
    }

    @Test
    fun `relative luminance spans the full range`() {
        assertTrue(abs(Color.Black.relativeLuminance() - 0f) < 0.001f)
        assertTrue(abs(Color.White.relativeLuminance() - 1f) < 0.001f)
    }
}
