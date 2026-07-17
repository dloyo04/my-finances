package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryPaletteTest {
    @Test
    fun `light category palette matches the design token sheet in order`() {
        assertEquals(
            listOf(
                Color(0xFF1F6F54),
                Color(0xFF2C8CB8),
                Color(0xFFC79118),
                Color(0xFFB3241A),
                Color(0xFFB0B8B1),
            ),
            lightCategoryPalette,
        )
    }

    @Test
    fun `dark category palette matches the design token sheet in order`() {
        assertEquals(
            listOf(
                Color(0xFF5FB88A),
                Color(0xFF5FB8E6),
                Color(0xFFE6B44E),
                Color(0xFFFF6B5A),
                Color(0xFF7C8B84),
            ),
            darkCategoryPalette,
        )
    }
}
