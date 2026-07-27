package com.myfinances.designsystem.color

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * `Color` packs sRGB at 8 bits per channel, so `Color.White.copy(alpha =
 * 0.42f)` stores `107/255 = 0.41960785f`, not `0.42f` exactly. Every
 * assertion below tolerates that 1/255 packing step.
 */
private const val ALPHA_TOLERANCE = 0.004f

class GlassColorsTest {
    @Test
    fun `light glass tokens match the design token sheet exactly`() {
        assertEquals(0.42f, lightBiyuyoGlassColors.glass.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.72f, lightBiyuyoGlassColors.glassBorder.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.62f, lightBiyuyoGlassColors.glassModal.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.85f, lightBiyuyoGlassColors.glassModalBorder.alpha, absoluteTolerance = ALPHA_TOLERANCE)

        // All four light tokens are white; only the alpha varies.
        listOf(
            lightBiyuyoGlassColors.glass,
            lightBiyuyoGlassColors.glassBorder,
            lightBiyuyoGlassColors.glassModal,
            lightBiyuyoGlassColors.glassModalBorder,
        ).forEach { color ->
            assertEquals(1f, color.red, absoluteTolerance = ALPHA_TOLERANCE)
            assertEquals(1f, color.green, absoluteTolerance = ALPHA_TOLERANCE)
            assertEquals(1f, color.blue, absoluteTolerance = ALPHA_TOLERANCE)
        }
    }

    @Test
    fun `dark glass tokens match the design token sheet exactly`() {
        assertEquals(0.09f, darkBiyuyoGlassColors.glass.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.16f, darkBiyuyoGlassColors.glassBorder.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.55f, darkBiyuyoGlassColors.glassModal.alpha, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(0.14f, darkBiyuyoGlassColors.glassModalBorder.alpha, absoluteTolerance = ALPHA_TOLERANCE)

        // glass, glassBorder and glassModalBorder are white; glassModal is the
        // one dark-theme exception, rgba(20,17,18,.55) — the Bosque dark
        // `surface`, restated as a literal so the modal keeps its own intent.
        listOf(darkBiyuyoGlassColors.glass, darkBiyuyoGlassColors.glassBorder, darkBiyuyoGlassColors.glassModalBorder)
            .forEach { color ->
                assertEquals(1f, color.red, absoluteTolerance = ALPHA_TOLERANCE)
                assertEquals(1f, color.green, absoluteTolerance = ALPHA_TOLERANCE)
                assertEquals(1f, color.blue, absoluteTolerance = ALPHA_TOLERANCE)
            }

        assertEquals(20f / 255f, darkBiyuyoGlassColors.glassModal.red, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(17f / 255f, darkBiyuyoGlassColors.glassModal.green, absoluteTolerance = ALPHA_TOLERANCE)
        assertEquals(18f / 255f, darkBiyuyoGlassColors.glassModal.blue, absoluteTolerance = ALPHA_TOLERANCE)
    }

    @Test
    fun `glass and glassModal remain distinct instances in both themes`() {
        assertNotEquals(lightBiyuyoGlassColors.glass, lightBiyuyoGlassColors.glassModal)
        assertNotEquals(darkBiyuyoGlassColors.glass, darkBiyuyoGlassColors.glassModal)
    }
}
