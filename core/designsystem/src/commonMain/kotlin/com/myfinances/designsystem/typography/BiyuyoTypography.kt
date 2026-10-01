package com.myfinances.designsystem.typography

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The design's named text styles, built from the two vendored font families. */
data class BiyuyoTypography(
    val display: TextStyle,
    val amountInput: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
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
 * Only [display] carries the tabular-figures tag. The design applies
 * `font-feature-settings:'tnum'` to exactly two elements — the balance and the
 * clock — and both are JetBrains Mono, so the tag is already a no-op there.
 * It is kept on [display] to state the intent the design states. The Hanken
 * styles deliberately go without: tabular figures widen digits to a fixed
 * advance, which is what a column of amounts wants and what running prose
 * does not.
 */
fun biyuyoTypography(
    hanken: FontFamily,
    mono: FontFamily,
    contentColor: Color,
): BiyuyoTypography {
    val display = TextStyle(
        fontFamily = mono,
        color = contentColor,
        fontSize = 42.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = TABULAR_FIGURES,
    )
    return BiyuyoTypography(
        display = display,
        // The figure being typed on the entry form: the display face drawn at the
        // reference's 46px. Promoted once a third copy of `display.copy(fontSize =
        // 46.sp)` appeared — two in AmountDisplay's previews, one in AmountEntryField.
        amountInput = display.copy(fontSize = 46.sp),
        headline = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        ),
        title = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        ),
        body = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        ),
        // Body text one step heavier, for a value or a row title that sits among
        // labels that only describe: a form field's chosen value, a toggle row's
        // title. Promoted once two edit forms each carried a private SemiBold copy.
        // `label` has the weight but not the size (13 against 15).
        bodyStrong = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        label = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        // Promoted from four private `11.sp` constants that had grown independently
        // in StatusBadge, AccountCard, EntryRow and the dock. Each documented itself
        // as a one-off calibration, and each was reaching for the same thing: text
        // that ANNOTATES something already carrying the meaning — a pill on a row, a
        // provider under a balance, a word under a glyph. At `label`'s 13sp all four
        // competed with the content they were annotating.
        caption = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        ),
    )
}
