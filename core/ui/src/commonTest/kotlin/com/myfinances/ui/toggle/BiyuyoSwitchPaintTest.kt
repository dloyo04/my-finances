package com.myfinances.ui.toggle

import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoSemanticColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private val themes = listOf(
    lightBiyuyoColors to lightBiyuyoSemanticColors,
    darkBiyuyoColors to darkBiyuyoSemanticColors,
)

class BiyuyoSwitchPaintTest {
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
