package com.nomoney.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SemanticColorsTest {
    @Test
    fun `light semantic roles with backgrounds match the NoMoney palette`() {
        assertEquals(
            listOf(
                Color(0xFF147C3B) to Color(0xFFDFF3E7),
                Color(0xFFBA412C) to Color(0xFFFCE7E1),
                Color(0xFF4A4C80) to Color(0xFFE4E5F5),
            ),
            with(lightNoMoneySemanticColors) {
                listOf(
                    income.fg to income.bg,
                    expense.fg to expense.bg,
                    transfer.fg to transfer.bg,
                )
            },
        )
    }

    @Test
    fun `dark semantic roles with backgrounds match the NoMoney palette`() {
        assertEquals(
            listOf(
                Color(0xFF4ADE80) to Color(0xFF123322),
                Color(0xFFFCA98F) to Color(0xFF3B1F18),
                Color(0xFFB5B9F0) to Color(0xFF21223D),
            ),
            with(darkNoMoneySemanticColors) {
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
        assertEquals(Color(0xFF9C5F07), lightNoMoneySemanticColors.adjustment.fg)
        assertEquals(Color(0xFFFAEFD6), lightNoMoneySemanticColors.adjustment.bg)
        assertEquals(Color(0xFFFBBF24), darkNoMoneySemanticColors.adjustment.fg)
        assertEquals(Color(0xFF33260B), darkNoMoneySemanticColors.adjustment.bg)
    }

    @Test
    fun `destructive is an action accent with no pale container background`() {
        assertEquals(Color(0xFFB91C1C), lightNoMoneySemanticColors.destructive.fg)
        assertNull(lightNoMoneySemanticColors.destructive.bg)
        assertEquals(Color(0xFFF87171), darkNoMoneySemanticColors.destructive.fg)
        assertNull(darkNoMoneySemanticColors.destructive.bg)
    }
}
