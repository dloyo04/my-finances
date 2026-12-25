package com.nomoney.designsystem.typography

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The Nothing OS type scale built from dot-matrix display, geometric sans, and tabular mono. */
data class NoMoneyTypography(
    val display: TextStyle,
    val amountInput: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** Uppercase technical micro-label (`11sp` tabular monospace with `0.08em` tracking). */
    val monoLabel: TextStyle = caption,
)

/**
 * Digit feature tag for figures that must keep a fixed advance width when
 * their value changes. Pinned to the CSS-conformant quoted tag form so Android
 * and iOS/Skia interpret it consistently.
 */
private const val TABULAR_FIGURES = "\"tnum\""

/** Subtle editorial tracking for Nothing Serif (`NType82-Headline`) titles. */
private val titleSerifTracking = (-0.01).em

/** Tracking for Nothing dot-matrix (`Ndot57`) big card figures. */
private val dotNumberTracking = 0.04.em

/** Tracking applied to uppercase technical monospace labels (`.micro-label`). */
private val monoLabelTracking = 0.08.em

/**
 * Builds the Nothing OS type scale. [dotDisplay] defaults to [hanken] so
 * call sites passing the legacy 3-argument signature keep compiling.
 */
fun nomoneyTypography(
    hanken: FontFamily,
    mono: FontFamily,
    contentColor: Color,
    dotDisplay: FontFamily = hanken,
): NoMoneyTypography {
    // Typography hierarchy:
    // - `headline` / `title`: Nothing Serif (`NType82-Headline` locally; Hanken Grotesk SIL OFL in Git)
    // - `display` / `amountInput`: Nothing Dots (`Ndot57` locally; DotGothic16 SIL OFL in Git) for big card numbers
    // - `body` / `bodyStrong` / `label` / `caption` / `monoLabel`: JetBrains Mono for paragraphs and UI text
    val display = TextStyle(
        fontFamily = dotDisplay,
        color = contentColor,
        fontSize = 38.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = dotNumberTracking,
        fontFeatureSettings = TABULAR_FIGURES,
    )
    return NoMoneyTypography(
        display = display,
        amountInput = display.copy(fontSize = 42.sp),
        headline = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = titleSerifTracking,
        ),
        title = TextStyle(
            fontFamily = hanken,
            color = contentColor,
            fontSize = 21.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = titleSerifTracking,
        ),
        body = TextStyle(
            fontFamily = mono,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 20.sp,
        ),
        bodyStrong = TextStyle(
            fontFamily = mono,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
        ),
        label = TextStyle(
            fontFamily = mono,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        ),
        caption = TextStyle(
            fontFamily = mono,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
        ),
        monoLabel = TextStyle(
            fontFamily = mono,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = monoLabelTracking,
            fontFeatureSettings = TABULAR_FIGURES,
        ),
    )
}
