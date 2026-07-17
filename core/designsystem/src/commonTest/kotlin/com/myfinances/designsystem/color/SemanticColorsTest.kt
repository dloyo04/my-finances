package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SemanticColorsTest {
    @Test
    fun `light semantic roles with backgrounds match the design token sheet`() {
        assertEquals(
            listOf(
                Color(0xFF1F6F54) to Color(0xFFDCF2E7),
                Color(0xFFE0654F) to Color(0xFFFBE6E0),
                Color(0xFF556785) to Color(0xFFE6EAF1),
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
    fun `dark semantic roles with backgrounds match the design token sheet`() {
        assertEquals(
            listOf(
                Color(0xFF5FB88A) to Color(0xFF123528),
                Color(0xFFF0987F) to Color(0xFF3A211C),
                Color(0xFF9DB0D0) to Color(0xFF1E2532),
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
    fun `adjustment foreground matches the design token sheet and has no background`() {
        assertEquals(Color(0xFFC79118), lightBiyuyoSemanticColors.adjustment.fg)
        assertNull(lightBiyuyoSemanticColors.adjustment.bg)
        assertEquals(Color(0xFFE6B44E), darkBiyuyoSemanticColors.adjustment.fg)
        assertNull(darkBiyuyoSemanticColors.adjustment.bg)
    }
}
