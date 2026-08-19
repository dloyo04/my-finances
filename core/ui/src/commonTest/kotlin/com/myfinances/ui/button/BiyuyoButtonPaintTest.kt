package com.myfinances.ui.button

import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoSemanticColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ui.color.onColorFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * The two themes as matched pairs. Surface roles and semantic roles have to
 * come from the SAME theme — pairing a light palette with dark semantics would
 * measure a combination the app never renders.
 */
private val themes: List<Pair<BiyuyoColors, BiyuyoSemanticColors>> = listOf(
    lightBiyuyoColors to lightBiyuyoSemanticColors,
    darkBiyuyoColors to darkBiyuyoSemanticColors,
)

class BiyuyoButtonPaintTest {
    @Test
    fun `Filled Button role follows primary contrast on both glass and solid`() {
        for ((colors, semantic) in themes) {
            val glassPaint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Button,
                colors = colors,
                semanticColors = semantic,
                onGlass = true,
            )
            val solidPaint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Button,
                colors = colors,
                semanticColors = semantic,
                onGlass = false,
            )

            assertEquals(onColorFor(colors.primary), glassPaint.content)
            assertEquals(onColorFor(colors.primary), solidPaint.content)
        }
    }

    @Test
    fun `Filled Card role content follows primary contrast in both themes`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Card,
                colors = colors,
                semanticColors = semantic,
                onGlass = true,
            )

            assertEquals(onColorFor(colors.primary), paint.content)
        }
    }

    @Test
    fun `Destructive content follows the destructive fill's contrast in both themes`() {
        // The destructive red is DARK in light theme and LIGHT in dark, so a
        // fixed white label is unreadable in one of them. Resolving through
        // `onColorFor` is what makes the variant work in both, and this is the
        // assertion that fails if someone hardcodes the label colour.
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(
                variant = ButtonVariant.Destructive,
                role = SurfaceRole.Button,
                colors = colors,
                semanticColors = semantic,
                onGlass = false,
            )

            assertEquals(onColorFor(semantic.destructive.fg), paint.content)
        }
    }

    @Test
    fun `Destructive is painted differently from Filled so the two never look alike`() {
        // If the variant ever resolved to primary, every archive confirmation
        // in the app would quietly become an ordinary button — the exact
        // failure the variant was added to prevent, and invisible in a test
        // that only checked Destructive against itself.
        for ((colors, semantic) in themes) {
            assertNotEquals(
                colors.primary,
                semantic.destructive.fg,
                "the destructive fill collapsed into primary",
            )
        }
    }

    @Test
    fun `Destructive draws no border because the fill alone carries it`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(
                variant = ButtonVariant.Destructive,
                role = SurfaceRole.Button,
                colors = colors,
                semanticColors = semantic,
                onGlass = false,
            )

            assertEquals(null, paint.border)
        }
    }
}
