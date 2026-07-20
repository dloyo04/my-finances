package com.myfinances.designsystem.typography

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The design's five named text styles, built from the two vendored font families. */
data class BiyuyoTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
)

/**
 * Digit feature tag for figures that must keep a fixed advance width when
 * their value changes. Pinned to the CSS-conformant quoted tag form, not the
 * bare form the PRD's type-scale snippet shows: `TextPaint.setFontFeatureSettings`
 * documents its grammar as matching the CSS `font-feature-settings` property,
 * which requires the tag in quotes, and whether iOS/Skia tolerates the bare
 * form the way Android's parser does is unverified. The quoted form removes
 * that variable.
 */
private const val TABULAR_FIGURES = "\"tnum\""

/**
 * Builds the design's type scale. Font families are parameters rather than
 * resolved inside this function: [org.jetbrains.compose.resources.Font] is
 * itself `@Composable`, so resolving the families here would require a
 * Compose runtime to construct even a single [TextStyle], making scenarios
 * like the tabular-figures tag unassertable in a plain unit test.
 *
 * Every style carries the tabular-figures tag, per the design's directive
 * that it belongs in the theme, not at each call site. On [mono] this is a
 * no-op — JetBrains Mono's digits already share one advance width by being
 * monospaced — but it is what keeps digits in [hanken]-rendered figures (the
 * dashboard clock) from shifting width as their value changes.
 */
fun biyuyoTypography(hanken: FontFamily, mono: FontFamily): BiyuyoTypography = BiyuyoTypography(
    display = TextStyle(
        fontFamily = mono,
        fontSize = 42.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
    headline = TextStyle(
        fontFamily = hanken,
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
    title = TextStyle(
        fontFamily = hanken,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
    body = TextStyle(
        fontFamily = hanken,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
    label = TextStyle(
        fontFamily = hanken,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
)
