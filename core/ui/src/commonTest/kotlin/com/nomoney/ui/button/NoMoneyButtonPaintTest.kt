package com.nomoney.ui.button

import androidx.compose.ui.graphics.Color
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneySemanticColors
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneySemanticColors
import com.nomoney.ui.color.relativeLuminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val themes = listOf(lightNoMoneyColors to lightNoMoneySemanticColors, darkNoMoneyColors to darkNoMoneySemanticColors)

private fun contrast(a: Color, b: Color): Float {
    val l1 = a.relativeLuminance()
    val l2 = b.relativeLuminance()
    return (max(l1, l2) + .05f) / (min(l1, l2) + .05f)
}

class NoMoneyButtonPaintTest {
    @Test fun `primary inverts the theme and financial direction cannot recolor it`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(ButtonVariant.Filled, colors, semantic)
            assertEquals(colors.onSurface, paint.fill)
            assertTrue(paint.dot != null)
            for (tint in listOf(semantic.income.fg, semantic.expense.fg, semantic.transfer.fg)) {
                assertEquals(paint, buttonPaint(ButtonVariant.Filled, colors, semantic, tint))
            }
        }
    }

    @Test fun `secondary variants share a quiet surface with no dots`() {
        for ((colors, semantic) in themes) {
            val tonal = buttonPaint(ButtonVariant.Tonal, colors, semantic)
            assertEquals(colors.surfaceVariant, tonal.fill)
            assertNull(tonal.dot)
            assertEquals(tonal, buttonPaint(ButtonVariant.Outlined, colors, semantic))
        }
    }

    @Test fun `local compact API defaults to neutral and selects emphasis explicitly`() {
        assertEquals(ButtonVariant.Compact, compactButtonVariant(CompactActionRole.Secondary))
        assertEquals(ButtonVariant.Filled, compactButtonVariant(CompactActionRole.Primary))
        assertEquals(ButtonVariant.Destructive, compactButtonVariant(CompactActionRole.Destructive))
        for ((colors, semantic) in themes) {
            val neutral = buttonPaint(compactButtonVariant(CompactActionRole.Secondary), colors, semantic)
            assertEquals(colors.surfaceVariant, neutral.fill)
            assertNull(neutral.dot)
        }
    }

    @Test fun `compact tint is readable semantic ink and never becomes its fill`() {
        for ((colors, semantic) in themes) {
            for (tint in listOf(colors.onSurface, colors.onSurfaceVariant, semantic.expense.fg, colors.background)) {
                val paint = buttonPaint(ButtonVariant.Compact, colors, semantic, tint)
                assertEquals(colors.surfaceVariant, paint.fill)
                assertNull(paint.dot)
                for (progress in listOf(0f, 1f)) {
                    assertTrue(contrast(paint.content, requireNotNull(pressedButtonFill(paint, progress))) >= 4.5f)
                }
            }
        }
    }

    @Test fun `destructive alone has a solid red fill and no decorative dots`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(ButtonVariant.Destructive, colors, semantic)
            assertEquals(colors.primary, paint.fill)
            assertNull(paint.dot)
        }
    }

    @Test fun `disabled actions lose their signal and use a neutral surface`() {
        for ((colors, semantic) in themes) {
            for (variant in ButtonVariant.entries) {
                val paint = buttonPaint(variant, colors, semantic, enabled = false)
                assertNull(paint.dot)
                assertEquals(if (variant == ButtonVariant.Text) null else colors.surfaceVariant, paint.fill)
                assertEquals(colors.onSurface3, paint.content)
            }
        }
    }

    @Test fun `text stays unframed and honors inline semantic ink`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(ButtonVariant.Text, colors, semantic, semantic.destructive.fg)
            assertNull(paint.fill)
            assertNull(paint.dot)
            assertEquals(semantic.destructive.fg, paint.content)
        }
    }

    @Test fun `normal and pressed text and LEDs remain legible in both themes`() {
        for ((colors, semantic) in themes) {
            for (variant in ButtonVariant.entries.filterNot { it == ButtonVariant.Text }) {
                val paint = buttonPaint(variant, colors, semantic)
                for (progress in listOf(0f, .5f, 1f)) {
                    val fill = requireNotNull(pressedButtonFill(paint, progress))
                    assertTrue(contrast(paint.content, fill) >= 4.5f, "$variant label contrast at $progress")
                    paint.dot?.let { assertTrue(contrast(it, fill) >= 3f, "$variant signal contrast at $progress") }
                }
            }
        }
    }
}
