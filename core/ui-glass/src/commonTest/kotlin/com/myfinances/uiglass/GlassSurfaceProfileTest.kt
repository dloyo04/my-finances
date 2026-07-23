package com.myfinances.uiglass

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [glassSurfaceProfile] is the pure role -> render-params mapping the full
 * glass tier draws from, mirroring `translucentProfile`'s exhaustive `when`
 * so a future [SurfaceRole] addition is a compile error here rather than a
 * silent fallthrough.
 */
class GlassSurfaceProfileTest {
    private val glass = BiyuyoGlassColors(
        glass = Color.White.copy(alpha = 0.42f),
        glassBorder = Color.White.copy(alpha = 0.72f),
        glassModal = Color.White.copy(alpha = 0.62f),
        glassModalBorder = Color.White.copy(alpha = 0.85f),
    )

    @Test
    fun `card profile uses the glass border and carries a highlight`() {
        val profile = glassSurfaceProfile(SurfaceRole.Card, glass)

        assertEquals(glass.glass, profile.fill)
        assertEquals(glass.glassBorder, profile.borderColor)
        assertTrue(profile.hasHighlight)
    }

    @Test
    fun `dock profile repeats the card border but omits the highlight`() {
        val profile = glassSurfaceProfile(SurfaceRole.Dock, glass)

        assertEquals(glass.glass, profile.fill)
        assertEquals(glass.glassBorder, profile.borderColor)
        assertFalse(profile.hasHighlight)
    }

    @Test
    fun `modal profile uses its own modal fill and border and carries no highlight`() {
        val profile = glassSurfaceProfile(SurfaceRole.Modal, glass)

        assertEquals(glass.glassModal, profile.fill)
        assertEquals(glass.glassModalBorder, profile.borderColor)
        assertFalse(profile.hasHighlight)
    }

    @Test
    fun `every role resolves a visible fill and border`() {
        for (role in SurfaceRole.entries) {
            val profile = glassSurfaceProfile(role, glass)
            assertTrue(profile.fill.alpha > 0f)
            assertTrue(profile.borderColor.alpha > 0f)
        }
    }
}
