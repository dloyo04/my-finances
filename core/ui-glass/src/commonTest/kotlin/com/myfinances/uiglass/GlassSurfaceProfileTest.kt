package com.myfinances.uiglass

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole
import kotlin.test.Test
import kotlin.test.assertEquals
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
    fun `card profile uses the glass fill and border`() {
        val profile = glassSurfaceProfile(SurfaceRole.Card, glass)

        assertEquals(glass.glass, profile.fill)
        assertEquals(glass.glassBorder, profile.borderColor)
    }

    @Test
    fun `dock profile repeats the card fill and border`() {
        val profile = glassSurfaceProfile(SurfaceRole.Dock, glass)

        assertEquals(glass.glass, profile.fill)
        assertEquals(glass.glassBorder, profile.borderColor)
    }

    @Test
    fun `modal profile uses its own modal fill and border`() {
        val profile = glassSurfaceProfile(SurfaceRole.Modal, glass)

        assertEquals(glass.glassModal, profile.fill)
        assertEquals(glass.glassModalBorder, profile.borderColor)
    }

    @Test
    fun `selection reuses the card fill and border rather than a fill of its own`() {
        // Selection differs from Card by how hard its TINT washes
        // (`glassTintAlpha`), not by the glass underneath it. A separate fill
        // here would double-count the emphasis and read as a second material.
        val selection = glassSurfaceProfile(SurfaceRole.Selection, glass)
        val card = glassSurfaceProfile(SurfaceRole.Card, glass)

        assertEquals(card, selection)
    }

    @Test
    fun `button uses normal glass and border and matches Card's tint exactly`() {
        val button = glassSurfaceProfile(SurfaceRole.Button, glass)

        assertEquals(glass.glass, button.fill)
        assertEquals(glass.glassBorder, button.borderColor)
        // No dedicated, weaker CTA alpha: Button must not read paler than the
        // Card-role FilledButton sitting beside it in the component catalog.
        assertEquals(
            glassTintAlpha(SurfaceRole.Card, isDark = false),
            glassTintAlpha(SurfaceRole.Button, isDark = false),
        )
        assertEquals(
            glassTintAlpha(SurfaceRole.Card, isDark = true),
            glassTintAlpha(SurfaceRole.Button, isDark = true),
        )
    }

    @Test
    fun `selection tint alpha remains unchanged`() {
        assertEquals(0.95f, glassTintAlpha(SurfaceRole.Selection, isDark = false))
        assertEquals(0.94f, glassTintAlpha(SurfaceRole.Selection, isDark = true))
    }

    @Test
    fun `every role resolves a visible fill`() {
        for (role in SurfaceRole.entries) {
            val profile = glassSurfaceProfile(role, glass)
            assertTrue(profile.fill.alpha > 0f)
        }
    }

    @Test
    fun `historical glass roles retain visible borders`() {
        val roles = listOf(
            SurfaceRole.Card,
            SurfaceRole.Dock,
            SurfaceRole.Modal,
            SurfaceRole.Selection,
        )

        for (role in roles) {
            assertTrue(glassSurfaceProfile(role, glass).borderColor.alpha > 0f)
        }
    }

    @Test
    fun `selection washes harder than a passive container in both themes`() {
        for (isDark in listOf(false, true)) {
            val selection = glassTintAlpha(SurfaceRole.Selection, isDark)
            for (role in listOf(SurfaceRole.Card, SurfaceRole.Dock, SurfaceRole.Modal)) {
                assertTrue(
                    selection > glassTintAlpha(role, isDark),
                    "Selection must out-wash $role (isDark=$isDark) so a selected pill beats its siblings",
                )
            }
        }
    }

    @Test
    fun `no role lets the backdrop dominate its tint`() {
        // There is deliberately NO assertion that one theme washes harder than
        // the other. An earlier version of this test claimed dark always
        // out-washes light, which is false: the alpha has to track the
        // luminance gap between the glass base and the tint, and that gap is
        // ~6x larger in light (0.823) than in dark (0.142) — so light needs the
        // HIGHER alpha. The direction is data-dependent, not an invariant.
        //
        // What IS invariant is the floor: below roughly three quarters the
        // backdrop contributes more than the brand color does, and the surface
        // stops reading as the color the caller asked for.
        val colorAccuracyRoles = listOf(
            SurfaceRole.Card,
            SurfaceRole.Dock,
            SurfaceRole.Modal,
            SurfaceRole.Selection,
            SurfaceRole.Button,
        )
        for (isDark in listOf(false, true)) {
            for (role in colorAccuracyRoles) {
                assertTrue(
                    glassTintAlpha(role, isDark) >= 0.75f,
                    "$role (isDark=$isDark) washes too weakly to carry a brand fill",
                )
            }
        }
    }

    @Test
    fun `no role ever washes fully opaque`() {
        // A tint at alpha 1 is paint, not glass — it would erase the refraction
        // the whole tier exists to render.
        for (isDark in listOf(false, true)) {
            for (role in SurfaceRole.entries) {
                val alpha = glassTintAlpha(role, isDark)
                assertTrue(alpha > 0f && alpha < 1f, "$role (isDark=$isDark) produced $alpha")
            }
        }
    }
}
