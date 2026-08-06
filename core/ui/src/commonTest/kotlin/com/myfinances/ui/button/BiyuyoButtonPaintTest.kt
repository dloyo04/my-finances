package com.myfinances.ui.button

import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ui.color.onColorFor
import kotlin.test.Test
import kotlin.test.assertEquals

class BiyuyoButtonPaintTest {
    @Test
    fun `Filled Button role follows primary contrast on both glass and solid`() {
        for (colors in listOf(lightBiyuyoColors, darkBiyuyoColors)) {
            val glassPaint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Button,
                colors = colors,
                onGlass = true,
            )
            val solidPaint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Button,
                colors = colors,
                onGlass = false,
            )

            assertEquals(onColorFor(colors.primary), glassPaint.content)
            assertEquals(onColorFor(colors.primary), solidPaint.content)
        }
    }

    @Test
    fun `Filled Card role content follows primary contrast in both themes`() {
        for (colors in listOf(lightBiyuyoColors, darkBiyuyoColors)) {
            val paint = buttonPaint(
                variant = ButtonVariant.Filled,
                role = SurfaceRole.Card,
                colors = colors,
                onGlass = true,
            )

            assertEquals(onColorFor(colors.primary), paint.content)
        }
    }
}
