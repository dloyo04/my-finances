package com.nomoney.ui.toggle

import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneySemanticColors
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneySemanticColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private val themes = listOf(
    lightNoMoneyColors to lightNoMoneySemanticColors,
    darkNoMoneyColors to darkNoMoneySemanticColors,
)

class NoMoneySwitchPaintTest {
    @Test
    fun `a checked switch is primary unless it is given a tint`() {
        for ((colors, _) in themes) {
            assertEquals(colors.primary, switchTrackColor(checked = true, colors = colors, checkedTint = null))
        }
    }

    @Test
    fun `a checked switch takes the tint it was given`() {
        for ((colors, semantic) in themes) {
            val tint = semantic.expense.fg

            assertEquals(tint, switchTrackColor(checked = true, colors = colors, checkedTint = tint))
            assertNotEquals(colors.primary, tint, "the tint collapsed into primary")
        }
    }

    @Test
    fun `an unchecked switch ignores the tint`() {
        for ((colors, semantic) in themes) {
            assertEquals(
                colors.surface3,
                switchTrackColor(checked = false, colors = colors, checkedTint = semantic.expense.fg),
            )
        }
    }
}
