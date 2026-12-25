package com.nomoney.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneyColors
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
        val card = solidProfile(SurfaceRole.Card, lightNoMoneyColors, tint = null)
        val dock = solidProfile(SurfaceRole.Dock, lightNoMoneyColors, tint = null)
        val modal = solidProfile(SurfaceRole.Modal, lightNoMoneyColors, tint = null)

        assertEquals(lightNoMoneyColors.surface, card.background)
        assertEquals(lightNoMoneyColors.surfaceVariant, dock.background)
        assertEquals(lightNoMoneyColors.surface, modal.background)
    }

    @Test
    fun `dark theme resolves the same role shape with dark neutrals`() {
        val card = solidProfile(SurfaceRole.Card, darkNoMoneyColors, tint = null)
        val dock = solidProfile(SurfaceRole.Dock, darkNoMoneyColors, tint = null)
        val modal = solidProfile(SurfaceRole.Modal, darkNoMoneyColors, tint = null)

        assertEquals(darkNoMoneyColors.surface, card.background)
        assertEquals(darkNoMoneyColors.surfaceVariant, dock.background)
        assertEquals(darkNoMoneyColors.surface, modal.background)
    }

    @Test
    fun `Button uses opaque primary and outline while staying flat in both themes`() {
        for (colors in listOf(lightNoMoneyColors, darkNoMoneyColors)) {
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
        for (colors in listOf(lightNoMoneyColors, darkNoMoneyColors)) {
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
            val profile = solidProfile(role, lightNoMoneyColors, tint = tint)
            assertEquals(tint, profile.background)
        }
    }

    @Test
    fun `no tint keeps the neutral outline border but a tint flattens it to transparent`() {
        val neutral = solidProfile(SurfaceRole.Card, lightNoMoneyColors, tint = null)
        val tinted = solidProfile(SurfaceRole.Card, lightNoMoneyColors, tint = Color(0xFFDCEEE4))

        assertEquals(lightNoMoneyColors.outline, neutral.borderColor)
        assertEquals(Color.Transparent, tinted.borderColor)
    }

    @Test
    fun `no tint keeps role shadow elevation but a tint flattens it to zero`() {
        val neutralCard = solidProfile(SurfaceRole.Card, lightNoMoneyColors, tint = null)
        val neutralDock = solidProfile(SurfaceRole.Dock, lightNoMoneyColors, tint = null)
        val neutralModal = solidProfile(SurfaceRole.Modal, lightNoMoneyColors, tint = null)
        val tintedCard = solidProfile(SurfaceRole.Card, lightNoMoneyColors, tint = Color(0xFFDCEEE4))

        assertTrue(neutralCard.shadowElevation > 0.dp)
        assertTrue(neutralDock.shadowElevation > neutralCard.shadowElevation)
        assertEquals(0.dp, neutralModal.shadowElevation)
        assertEquals(0.dp, tintedCard.shadowElevation)
    }

    @Test
    fun `no role carries a highlight — that is a translucent-only affordance`() {
        for (role in SurfaceRole.entries) {
            assertNull(solidProfile(role, lightNoMoneyColors, tint = null).highlight)
        }
    }

    @Test
    fun `SolidSurfaceStyle is a SurfaceStyle`() {
        assertIs<SurfaceStyle>(SolidSurfaceStyle)
    }
}
