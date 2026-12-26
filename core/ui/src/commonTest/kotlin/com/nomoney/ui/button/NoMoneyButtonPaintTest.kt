package com.nomoney.ui.button

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneySemanticColors
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneySemanticColors
import com.nomoney.ui.color.relativeLuminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val themes = listOf(lightNoMoneyColors to lightNoMoneySemanticColors, darkNoMoneyColors to darkNoMoneySemanticColors)
private fun contrast(a: Color, b: Color): Float {
    val l1 = a.relativeLuminance()
    val l2 = b.relativeLuminance()
    return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
}

class NoMoneyButtonPaintTest {
    @Test fun `primary places the accent only at the perimeter`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(ButtonVariant.Filled, colors, semantic)
            assertEquals(colors.background, paint.fill)
            assertEquals(colors.primary, paint.dot)
            assertEquals(colors.onSurface, paint.content)
        }
    }

    @Test fun `neutral secondary dots distinguish quieter actions`() {
        for ((colors, semantic) in themes) {
            val primary = buttonPaint(ButtonVariant.Filled, colors, semantic)
            val tonal = buttonPaint(ButtonVariant.Tonal, colors, semantic)
            val outline = buttonPaint(ButtonVariant.Outlined, colors, semantic)
            assertEquals(colors.onSurface3, tonal.dot)
            assertEquals(colors.onSurface3, outline.dot)
            assertNotEquals(primary.dot, tonal.dot)
            assertNotEquals(tonal.fill, outline.fill)
        }
    }

    @Test fun `destructive and explicit money roles remain distinct accents`() {
        for ((colors, semantic) in themes) {
            val destructive = buttonPaint(ButtonVariant.Destructive, colors, semantic)
            assertEquals(semantic.destructive.fg, destructive.dot)
            val custom = semantic.copy(destructive = semantic.destructive.copy(fg = colors.onSurface))
            assertEquals(colors.onSurface, buttonPaint(ButtonVariant.Destructive, colors, custom).dot)
            for (tint in listOf(semantic.income.fg, semantic.expense.fg, semantic.transfer.fg)) {
                val tinted = buttonPaint(ButtonVariant.Filled, colors, semantic, tint)
                assertEquals(tint, tinted.dot)
                assertEquals(colors.background, tinted.fill)
                assertEquals(colors.onSurface, tinted.content)
            }
        }
    }

    @Test fun `text stays unframed and retains explicit tint`() {
        for ((colors, semantic) in themes) {
            val paint = buttonPaint(ButtonVariant.Text, colors, semantic, semantic.expense.fg)
            assertNull(paint.fill)
            assertNull(paint.dot)
            assertEquals(semantic.expense.fg, paint.content)
            assertEquals(colors.onSurface, buttonPaint(ButtonVariant.Text, colors, semantic).content)
        }
    }

    @Test fun `enabled labels and perimeter contrast remain legible in both themes`() {
        for ((colors, semantic) in themes) {
            for (variant in listOf(ButtonVariant.Filled, ButtonVariant.Tonal, ButtonVariant.Outlined, ButtonVariant.Destructive)) {
                val paint = buttonPaint(variant, colors, semantic)
                val fill = requireNotNull(paint.fill)
                val accent = requireNotNull(paint.dot)
                assertTrue(contrast(paint.content, fill) >= 4.5f, "$variant label contrast")
                assertTrue(contrast(accent, fill) >= 3f, "$variant dot contrast")
                assertTrue(contrast(paint.content, lerp(fill, accent, 0.13f)) >= 4.5f, "$variant pressed label contrast")
            }
        }
    }
}
