package com.nomoney.designsystem.typography

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class NoMoneyTypographyTest {
    private val hanken = FontFamily.SansSerif
    private val mono = FontFamily.Monospace

    @Test
    fun `every named style matches the design's type scale exactly`() {
        val typography = nomoneyTypography(hanken, mono, contentColor = Color.Unspecified)

        assertEquals(
            listOf(
                Triple(mono, 42.sp, FontWeight.Bold),
                Triple(hanken, 28.sp, FontWeight.Bold),
                Triple(hanken, 20.sp, FontWeight.Bold),
                Triple(hanken, 15.sp, FontWeight.Medium),
                Triple(hanken, 13.sp, FontWeight.SemiBold),
                Triple(hanken, 11.sp, FontWeight.Medium),
            ),
            with(typography) {
                listOf(
                    Triple(display.fontFamily, display.fontSize, display.fontWeight),
                    Triple(headline.fontFamily, headline.fontSize, headline.fontWeight),
                    Triple(title.fontFamily, title.fontSize, title.fontWeight),
                    Triple(body.fontFamily, body.fontSize, body.fontWeight),
                    Triple(label.fontFamily, label.fontSize, label.fontWeight),
                    Triple(caption.fontFamily, caption.fontSize, caption.fontWeight),
                )
            },
        )
    }

    /**
     * The entry form's figure is the display face drawn larger, not a new face:
     * a copy that dropped the tabular tag or the weight would let the figure
     * jitter or thin out as digits are typed.
     */
    @Test
    fun `the amount input style is the display face at the entry form size`() {
        val typography = nomoneyTypography(hanken, mono, contentColor = Color.Unspecified)

        assertEquals(46.sp, typography.amountInput.fontSize)
        assertEquals(typography.display.copy(fontSize = 46.sp), typography.amountInput)
    }

    @Test
    fun `only the display style pins the CSS-conformant quoted tabular figures tag`() {
        val typography = nomoneyTypography(hanken, mono, contentColor = Color.Unspecified)

        assertEquals("\"tnum\"", typography.display.fontFeatureSettings)
        assertEquals(
            listOf(null, null, null, null, null),
            with(typography) {
                listOf(
                    headline.fontFeatureSettings,
                    title.fontFeatureSettings,
                    body.fontFeatureSettings,
                    label.fontFeatureSettings,
                    caption.fontFeatureSettings,
                )
            },
        )
    }

    @Test
    fun `font family parameters are threaded through rather than resolved internally`() {
        val typography = nomoneyTypography(hanken = FontFamily.Serif, mono = FontFamily.Cursive, contentColor = Color.Unspecified)

        assertEquals(FontFamily.Cursive, typography.display.fontFamily)
        assertEquals(FontFamily.Serif, typography.headline.fontFamily)
    }

    @Test
    fun `every style carries the content color so a raw style never renders black`() {
        // THE TRAP THIS GUARDS: `BasicText` comes from compose.foundation, which
        // has no `LocalContentColor`. A `TextStyle` whose color is
        // `Color.Unspecified` therefore resolves to literal BLACK — which looks
        // correct by accident in light and is invisible on a dark surface. Every
        // style must arrive pre-colored so that handing a raw
        // `typography.display` straight to `BasicText` is still theme-correct.
        val expected = Color(0xFF123456)
        val typography = nomoneyTypography(
            hanken = FontFamily.SansSerif,
            mono = FontFamily.Monospace,
            contentColor = expected,
        )

        for ((name, style) in listOf(
            "display" to typography.display,
            "amountInput" to typography.amountInput,
            "headline" to typography.headline,
            "title" to typography.title,
            "body" to typography.body,
            "label" to typography.label,
            "caption" to typography.caption,
        )) {
            assertEquals(expected, style.color, "$name must carry the theme's content color")
        }
    }
}
