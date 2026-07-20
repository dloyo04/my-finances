package com.myfinances.designsystem.typography

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class BiyuyoTypographyTest {
    private val hanken = FontFamily.SansSerif
    private val mono = FontFamily.Monospace

    @Test
    fun `five named styles match the design's type scale exactly`() {
        val typography = biyuyoTypography(hanken, mono)

        assertEquals(
            listOf(
                Triple(mono, 42.sp, FontWeight.Bold),
                Triple(hanken, 28.sp, FontWeight.Bold),
                Triple(hanken, 20.sp, FontWeight.Bold),
                Triple(hanken, 15.sp, FontWeight.Medium),
                Triple(hanken, 13.sp, FontWeight.SemiBold),
            ),
            with(typography) {
                listOf(
                    Triple(display.fontFamily, display.fontSize, display.fontWeight),
                    Triple(headline.fontFamily, headline.fontSize, headline.fontWeight),
                    Triple(title.fontFamily, title.fontSize, title.fontWeight),
                    Triple(body.fontFamily, body.fontSize, body.fontWeight),
                    Triple(label.fontFamily, label.fontSize, label.fontWeight),
                )
            },
        )
    }

    @Test
    fun `only the display style pins the CSS-conformant quoted tabular figures tag`() {
        val typography = biyuyoTypography(hanken, mono)

        assertEquals("\"tnum\"", typography.display.fontFeatureSettings)
        assertEquals(
            listOf(null, null, null, null),
            with(typography) {
                listOf(
                    headline.fontFeatureSettings,
                    title.fontFeatureSettings,
                    body.fontFeatureSettings,
                    label.fontFeatureSettings,
                )
            },
        )
    }

    @Test
    fun `font family parameters are threaded through rather than resolved internally`() {
        val typography = biyuyoTypography(hanken = FontFamily.Serif, mono = FontFamily.Cursive)

        assertEquals(FontFamily.Cursive, typography.display.fontFamily)
        assertEquals(FontFamily.Serif, typography.headline.fontFamily)
    }
}
