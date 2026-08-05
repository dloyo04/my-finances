package com.myfinances.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `solidProfile`'s decision layer, mirroring [SurfaceProfileTest]'s coverage
 * of `translucentProfile`: which role gets which neutral fill with no tint,
 * and how a caller-supplied tint overrides that neutral. Non-Button roles
 * flatten their border and shadow into a plain tinted chip.
 */
class SolidSurfaceStyleTest {
    @Test
    fun `Card and Modal share the surface neutral while Dock uses surfaceVariant`() {
        val card = solidProfile(SurfaceRole.Card, lightBiyuyoColors, tint = null)
        val dock = solidProfile(SurfaceRole.Dock, lightBiyuyoColors, tint = null)
        val modal = solidProfile(SurfaceRole.Modal, lightBiyuyoColors, tint = null)

        assertEquals(lightBiyuyoColors.surface, card.background)
        assertEquals(lightBiyuyoColors.surfaceVariant, dock.background)
        assertEquals(lightBiyuyoColors.surface, modal.background)
    }

    @Test
    fun `dark theme resolves the same role shape with dark neutrals`() {
        val card = solidProfile(SurfaceRole.Card, darkBiyuyoColors, tint = null)
        val dock = solidProfile(SurfaceRole.Dock, darkBiyuyoColors, tint = null)
        val modal = solidProfile(SurfaceRole.Modal, darkBiyuyoColors, tint = null)

        assertEquals(darkBiyuyoColors.surface, card.background)
        assertEquals(darkBiyuyoColors.surfaceVariant, dock.background)
        assertEquals(darkBiyuyoColors.surface, modal.background)
    }

    @Test
    fun `Button uses opaque primary and outline while staying flat in both themes`() {
        for (colors in listOf(lightBiyuyoColors, darkBiyuyoColors)) {
            val card = solidProfile(SurfaceRole.Card, colors, tint = null)
            val button = solidProfile(SurfaceRole.Button, colors, tint = colors.primary)

            assertEquals(colors.primary, button.background)
            assertEquals(1f, button.background.alpha)
            assertEquals(colors.outline, button.borderColor)
            assertEquals(card.borderWidth, button.borderWidth)
            assertNull(button.highlight)
            assertEquals(0.dp, button.shadowElevation)
            assertEquals(Color.Transparent, button.shadowColor)
        }
    }

    @Test
    fun `untinted Button uses surface and outline while staying flat in both themes`() {
        for (colors in listOf(lightBiyuyoColors, darkBiyuyoColors)) {
            val button = solidProfile(SurfaceRole.Button, colors, tint = null)

            assertEquals(colors.surface, button.background)
            assertEquals(colors.outline, button.borderColor)
            assertNull(button.highlight)
            assertEquals(0.dp, button.shadowElevation)
            assertEquals(Color.Transparent, button.shadowColor)
        }
    }

    @Test
    fun `a non-null tint replaces the neutral background for every role`() {
        val tint = Color(0xFFDCEEE4)

        for (role in SurfaceRole.entries) {
            val profile = solidProfile(role, lightBiyuyoColors, tint = tint)
            assertEquals(tint, profile.background)
        }
    }

    @Test
    fun `no tint keeps the neutral outline border but a tint flattens it to transparent`() {
        val neutral = solidProfile(SurfaceRole.Card, lightBiyuyoColors, tint = null)
        val tinted = solidProfile(SurfaceRole.Card, lightBiyuyoColors, tint = Color(0xFFDCEEE4))

        assertEquals(lightBiyuyoColors.outline, neutral.borderColor)
        assertEquals(Color.Transparent, tinted.borderColor)
    }

    @Test
    fun `no tint keeps role shadow elevation but a tint flattens it to zero`() {
        val neutralCard = solidProfile(SurfaceRole.Card, lightBiyuyoColors, tint = null)
        val neutralDock = solidProfile(SurfaceRole.Dock, lightBiyuyoColors, tint = null)
        val neutralModal = solidProfile(SurfaceRole.Modal, lightBiyuyoColors, tint = null)
        val tintedCard = solidProfile(SurfaceRole.Card, lightBiyuyoColors, tint = Color(0xFFDCEEE4))

        assertTrue(neutralCard.shadowElevation > 0.dp)
        assertTrue(neutralDock.shadowElevation > neutralCard.shadowElevation)
        assertEquals(0.dp, neutralModal.shadowElevation)
        assertEquals(0.dp, tintedCard.shadowElevation)
    }

    @Test
    fun `no role carries a highlight — that is a translucent-only affordance`() {
        for (role in SurfaceRole.entries) {
            assertNull(solidProfile(role, lightBiyuyoColors, tint = null).highlight)
        }
    }

    @Test
    fun `SolidSurfaceStyle is a SurfaceStyle`() {
        assertIs<SurfaceStyle>(SolidSurfaceStyle)
    }
}
