package com.myfinances.designsystem.surface

import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.darkBiyuyoGlassColors
import com.myfinances.designsystem.color.lightBiyuyoGlassColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SurfaceProfileTest {
    @Test
    fun `Card and Dock share background and border but only Card carries a highlight`() {
        val card = translucentProfile(SurfaceRole.Card, lightBiyuyoGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, lightBiyuyoGlassColors)

        assertEquals(card.background, dock.background)
        assertEquals(card.borderColor, dock.borderColor)
        assertNotNull(card.highlight)
        assertNull(dock.highlight)
    }

    @Test
    fun `Modal has neither shadow nor highlight and uses the modal glass tokens`() {
        val card = translucentProfile(SurfaceRole.Card, lightBiyuyoGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, lightBiyuyoGlassColors)

        assertEquals(0.dp, modal.shadowElevation)
        assertNull(modal.highlight)
        assertEquals(lightBiyuyoGlassColors.glassModal, modal.background)
        assertEquals(lightBiyuyoGlassColors.glassModalBorder, modal.borderColor)
        assertNotEquals(card.background, modal.background)
    }

    @Test
    fun `dark theme resolves the same role shape with dark glass tokens`() {
        val card = translucentProfile(SurfaceRole.Card, darkBiyuyoGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, darkBiyuyoGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, darkBiyuyoGlassColors)

        assertEquals(darkBiyuyoGlassColors.glass, card.background)
        assertEquals(darkBiyuyoGlassColors.glass, dock.background)
        assertEquals(darkBiyuyoGlassColors.glassModal, modal.background)
        assertNull(dock.highlight)
        assertNull(modal.highlight)
        assertNotNull(card.highlight)
    }

    @Test
    fun `shadow elevation invariants hold — never a frozen number`() {
        val card = translucentProfile(SurfaceRole.Card, lightBiyuyoGlassColors)
        val dock = translucentProfile(SurfaceRole.Dock, lightBiyuyoGlassColors)
        val modal = translucentProfile(SurfaceRole.Modal, lightBiyuyoGlassColors)

        assertEquals(0.dp, modal.shadowElevation)
        assertTrue(card.shadowElevation > 0.dp)
        assertTrue(dock.shadowElevation > card.shadowElevation)
    }
}
