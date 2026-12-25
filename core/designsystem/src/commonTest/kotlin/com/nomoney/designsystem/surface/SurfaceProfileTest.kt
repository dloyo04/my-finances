package com.nomoney.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneyGlassColors
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneyGlassColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SurfaceProfileTest {
    @Test
    fun `surface roles include the dedicated button role`() {
        assertTrue("Button" in SurfaceRole.entries.map { it.name })
    }

    @Test
    fun `Card and Dock share background and border but only Card carries a highlight`() {
        val card = translucentProfile(SurfaceRole.Card, lightNoMoneyGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, lightNoMoneyGlassColors)

        assertEquals(card.background, dock.background)
        assertEquals(card.borderColor, dock.borderColor)
        assertNotNull(card.highlight)
        assertNull(dock.highlight)
    }

    @Test
    fun `Button uses normal glass and border while staying flat in both themes`() {
        for (glass in listOf(lightNoMoneyGlassColors, darkNoMoneyGlassColors)) {
            val card = translucentProfile(SurfaceRole.Card, glass)
            val button = translucentProfile(SurfaceRole.Button, glass)

            assertEquals(glass.glass, button.background)
            assertEquals(glass.glassBorder, button.borderColor)
            assertEquals(card.borderWidth, button.borderWidth)
            assertNull(button.highlight)
            assertEquals(0.dp, button.shadowElevation)
            assertEquals(Color.Transparent, button.shadowColor)
        }
    }

    @Test
    fun `Button composites primary at the same 35 percent every other role uses`() {
        val themes = listOf(lightNoMoneyGlassColors to lightNoMoneyColors, darkNoMoneyGlassColors to darkNoMoneyColors)

        for ((glass, colors) in themes) {
            val button = translucentProfile(SurfaceRole.Button, glass)
            val card = translucentProfile(SurfaceRole.Card, glass)

            assertEquals(
                translucentBackground(card, colors.primary),
                translucentBackground(button, colors.primary),
                "Button must not read paler than the Card-role FilledButton beside it",
            )
        }
    }

    @Test
    fun `every tinted translucent role keeps the same tint wash`() {
        val roles = listOf(
            SurfaceRole.Card,
            SurfaceRole.Dock,
            SurfaceRole.Modal,
            SurfaceRole.Selection,
            SurfaceRole.Button,
        )

        for (role in roles) {
            val profile = translucentProfile(role, lightNoMoneyGlassColors)
            val expected = lightNoMoneyColors.primary.copy(alpha = 0.35f).compositeOver(profile.background)

            assertEquals(expected, translucentBackground(profile, lightNoMoneyColors.primary))
        }
    }

    @Test
    fun `untinted translucent roles keep their profile backgrounds`() {
        for (role in SurfaceRole.entries) {
            val profile = translucentProfile(role, lightNoMoneyGlassColors)

            assertEquals(profile.background, translucentBackground(profile, tint = null))
        }
    }

    @Test
    fun `Modal has neither shadow nor highlight and uses the modal glass tokens`() {
        val card = translucentProfile(SurfaceRole.Card, lightNoMoneyGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, lightNoMoneyGlassColors)

        assertEquals(0.dp, modal.shadowElevation)
        assertNull(modal.highlight)
        assertEquals(lightNoMoneyGlassColors.glassModal, modal.background)
        assertEquals(lightNoMoneyGlassColors.glassModalBorder, modal.borderColor)
        assertNotEquals(card.background, modal.background)
    }

    @Test
    fun `dark theme resolves the same role shape with dark glass tokens`() {
        val card = translucentProfile(SurfaceRole.Card, darkNoMoneyGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, darkNoMoneyGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, darkNoMoneyGlassColors)

        assertEquals(darkNoMoneyGlassColors.glass, card.background)
        assertEquals(darkNoMoneyGlassColors.glass, dock.background)
        assertEquals(darkNoMoneyGlassColors.glassModal, modal.background)
        assertNull(dock.highlight)
        assertNull(modal.highlight)
        assertNotNull(card.highlight)
    }

    @Test
    fun `shadow elevation invariants hold — never a frozen number`() {
        val card = translucentProfile(SurfaceRole.Card, lightNoMoneyGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, lightNoMoneyGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, lightNoMoneyGlassColors)

        assertEquals(0.dp, modal.shadowElevation)
        assertTrue(card.shadowElevation > 0.dp)
        assertTrue(dock.shadowElevation > card.shadowElevation)
    }
}
