package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class BiyuyoColorsTest {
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
            with(lightBiyuyoColors) {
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
            with(darkBiyuyoColors) {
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
        assertEquals(transcribedFromTheReference, lightBiyuyoColors.scrim)
        assertEquals(transcribedFromTheReference, darkBiyuyoColors.scrim)
    }
}
