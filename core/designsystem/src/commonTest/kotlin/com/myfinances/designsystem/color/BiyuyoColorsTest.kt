package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class BiyuyoColorsTest {
    @Test
    fun `light surface roles match the design token sheet`() {
        assertEquals(
            listOf(
                Color(0xFFEEF3F0),
                Color(0xFFFFFFFF),
                Color(0xFFE6ECE8),
                Color(0xFFD8E2DC),
                Color(0xFF0B1F3B),
                Color(0xFF46586B),
                Color(0xFF7C8B9A),
                Color(0xFFDCE6E1),
                Color(0xFFEAF0EC),
                Color(0xFF1F6F54),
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
                Color(0xFF0E1613),
                Color(0xFF16211D),
                Color(0xFF1D2A26),
                Color(0xFF26332E),
                Color(0xFFEAF1EC),
                Color(0xFFA6B4AE),
                Color(0xFF7C8B84),
                Color(0xFF27322D),
                Color(0xFF1E2925),
                Color(0xFF5FB88A),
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
}
