package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SemanticColorsTest {
    @Test
    fun `light semantic roles with backgrounds match the Biyuyo palette`() {
        assertEquals(
            listOf(
                Color(0xFF1F6F54) to Color(0xFFDCEEE4),
                Color(0xFFE0654F) to Color(0xFFFBE6E0),
                Color(0xFF6E96C4) to Color(0xFFE6EDF5),
            ),
            with(lightBiyuyoSemanticColors) {
                listOf(
                    income.fg to income.bg,
                    expense.fg to expense.bg,
                    transfer.fg to transfer.bg,
                )
            },
        )
    }

    @Test
    fun `dark semantic roles with backgrounds match the Biyuyo palette`() {
        assertEquals(
            listOf(
                Color(0xFF5FB88A) to Color(0xFF173A2D),
                Color(0xFFF0987F) to Color(0xFF3A211C),
                Color(0xFFB7D0E8) to Color(0xFF1F2C38),
            ),
            with(darkBiyuyoSemanticColors) {
                listOf(
                    income.fg to income.bg,
                    expense.fg to expense.bg,
                    transfer.fg to transfer.bg,
                )
            },
        )
    }

    @Test
    fun `adjustment matches the design token sheet's warning container`() {
        assertEquals(Color(0xFFC79118), lightBiyuyoSemanticColors.adjustment.fg)
        assertEquals(Color(0xFFF7EFD9), lightBiyuyoSemanticColors.adjustment.bg)
        assertEquals(Color(0xFFE6B44E), darkBiyuyoSemanticColors.adjustment.fg)
        assertEquals(Color(0xFF332711), darkBiyuyoSemanticColors.adjustment.bg)
    }

    @Test
    fun `destructive is an action accent with no pale container background`() {
        assertEquals(Color(0xFFB3241A), lightBiyuyoSemanticColors.destructive.fg)
        assertNull(lightBiyuyoSemanticColors.destructive.bg)
        assertEquals(Color(0xFFFF6B5A), darkBiyuyoSemanticColors.destructive.fg)
        assertNull(darkBiyuyoSemanticColors.destructive.bg)
    }
}
