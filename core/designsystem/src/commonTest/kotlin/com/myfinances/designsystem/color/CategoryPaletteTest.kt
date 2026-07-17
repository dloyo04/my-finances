package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryPaletteTest {
    @Test
    fun `light category palette matches the Reportes donut in order`() {
        assertEquals(
            listOf(
                Color(0xFFB3241A),
                Color(0xFF2C8CB8),
                Color(0xFFC79118),
                Color(0xFF8A5CC0),
                Color(0xFF3E9B6C),
            ),
            lightCategoryPalette,
        )
    }

    @Test
    fun `dark category palette matches the Reportes donut in order`() {
        assertEquals(
            listOf(
                Color(0xFFFF6B5A),
                Color(0xFF5FB8E6),
                Color(0xFFE6B44E),
                Color(0xFFB98CE6),
                Color(0xFF7FD1A8),
            ),
            darkCategoryPalette,
        )
    }
}
