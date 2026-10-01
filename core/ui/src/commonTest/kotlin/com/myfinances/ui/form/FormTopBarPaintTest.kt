package com.myfinances.ui.form

import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The save glyph's tint as a pure function of [FormTopBar]'s `saveEnabled`,
 * mirroring [com.myfinances.ui.button.buttonPaint]'s own precedent: the
 * mapping this component owns is testable without rendering a frame, and the
 * `animateColorAsState` inside the composable only ever animates BETWEEN the
 * two values this function returns.
 */
private val themes: List<BiyuyoColors> = listOf(lightBiyuyoColors, darkBiyuyoColors)

class FormTopBarPaintTest {
    @Test
    fun `an invalid form tints the save glyph text 3`() {
        for (colors in themes) {
            assertEquals(colors.onSurface3, formTopBarSaveTint(saveEnabled = false, colors = colors))
        }
    }

    @Test
    fun `a valid form tints the save glyph primary`() {
        for (colors in themes) {
            assertEquals(colors.primary, formTopBarSaveTint(saveEnabled = true, colors = colors))
        }
    }

    @Test
    fun `a valid form tints the save glyph with the tint it was given`() {
        for (colors in themes) {
            val tint = colors.surface3
            assertEquals(tint, formTopBarSaveTint(saveEnabled = true, colors = colors, saveTint = tint))
        }
    }

    @Test
    fun `an invalid form ignores the save tint so it never looks ready`() {
        // The tint says what kind of entry is being saved; it must not make a
        // form that cannot be saved yet look as though it can.
        for (colors in themes) {
            assertEquals(
                colors.onSurface3,
                formTopBarSaveTint(saveEnabled = false, colors = colors, saveTint = colors.surface3),
            )
        }
    }
}
