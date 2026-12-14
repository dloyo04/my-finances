package com.nomoney.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NoMoneyColorsTest {
    @Test
    fun `light surface roles match the design token sheet`() {
        assertEquals(
            listOf(
                Color(0xFFF4F1F2),
                Color(0xFFFFFFFF),
                Color(0xFFEAE6E8),
                Color(0xFFDBD6D9),
                Color(0xFF0B0909),
                Color(0xFF4E494C),
                Color(0xFF837D80),
                Color(0xFFE4DFE1),
                Color(0xFFF0EBEE),
                Color(0xFF2E4540),
            ),
            with(lightNoMoneyColors) {
                listOf(
                    background, surface, surfaceVariant, surface3,
                    onSurface, onSurfaceVariant, onSurface3,
                    outline, outlineSoft, primary,
                )
            },
        )
    }

    @Test
    fun `dark surface roles match the design token sheet`() {
        assertEquals(
            listOf(
                Color(0xFF0B0909),
                Color(0xFF141112),
                Color(0xFF1E1A1C),
                Color(0xFF302A2E),
                Color(0xFFF2EFF0),
                Color(0xFFB6B0B3),
                Color(0xFF908A8C),
                Color(0xFF302A2E),
                Color(0xFF1E1A1C),
                Color(0xFF4C7B71),
            ),
            with(darkNoMoneyColors) {
                listOf(
                    background, surface, surfaceVariant, surface3,
                    onSurface, onSurfaceVariant, onSurface3,
                    outline, outlineSoft, primary,
                )
            },
        )
    }

    @Test
    fun `backdrop blue resolves to the mesh gradient blue and is not a surface role`() {
        assertEquals(Color(0xFF2F6FB0), backdropBlue)
    }

    @Test
    fun `light and dark scrim share the reference's half-alpha near-black`() {
        // The scrim dims the backdrop behind a modal overlay, not a themed
        // surface, so both themes deliberately resolve to the same value.
        // The literal is pinned because it is transcribed: the reference menu
        // screen tints its scrim very slightly green rather than using pure
        // black, and a later edit that rounded it back to black would be a
        // silent drift away from the design nobody would otherwise notice.
        val transcribedFromTheReference = Color(0x80080A09)
        assertEquals(transcribedFromTheReference, lightNoMoneyColors.scrim)
        assertEquals(transcribedFromTheReference, darkNoMoneyColors.scrim)
    }

    @Test
    fun `outlineStrong is heavier than outline in both themes`() {
        // The whole reason it exists. If the two ever converge, the dashed
        // affordances it was added for — the add-tag chip, the clear-filters
        // chip, the backup file picker — go back to disappearing against the
        // fill they sit on, which is a defect that looks like nothing at all.
        assertTrue(
            lightNoMoneyColors.outlineStrong != lightNoMoneyColors.outline,
            "light outlineStrong collapsed into outline",
        )
        assertTrue(
            darkNoMoneyColors.outlineStrong != darkNoMoneyColors.outline,
            "dark outlineStrong collapsed into outline",
        )
    }

    @Test
    fun `primarySoft is a ground of its own rather than the primary it is named for`() {
        // It is a WASH to sit under content, so painting it with `primary`
        // would make every panel it grounds unreadable. Asserting the
        // difference is what stops a later "simplification" from aliasing it.
        assertTrue(
            lightNoMoneyColors.primarySoft != lightNoMoneyColors.primary,
            "light primarySoft aliased primary",
        )
        assertTrue(
            darkNoMoneyColors.primarySoft != darkNoMoneyColors.primary,
            "dark primarySoft aliased primary",
        )
    }

    @Test
    fun `both new roles carry their own value rather than falling back to a default`() {
        // Both default to a neighbouring role so the dev catalog's many
        // palettes still construct. The two PRODUCTION themes must not be
        // taking that fallback — if they are, the transcribed values never
        // made it in and every surface using them is quietly a shade off.
        assertTrue(
            lightNoMoneyColors.outlineStrong != lightNoMoneyColors.outline &&
                lightNoMoneyColors.primarySoft != lightNoMoneyColors.surfaceVariant,
            "the light theme is falling back to the defaults",
        )
        assertTrue(
            darkNoMoneyColors.outlineStrong != darkNoMoneyColors.outline &&
                darkNoMoneyColors.primarySoft != darkNoMoneyColors.surfaceVariant,
            "the dark theme is falling back to the defaults",
        )
    }
}
