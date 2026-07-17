package com.myfinances.designsystem.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.myfinances.designsystem.generated.resources.Res
import com.myfinances.designsystem.generated.resources.hanken_grotesk_400
import com.myfinances.designsystem.generated.resources.hanken_grotesk_500
import com.myfinances.designsystem.generated.resources.hanken_grotesk_600
import com.myfinances.designsystem.generated.resources.hanken_grotesk_700
import com.myfinances.designsystem.generated.resources.hanken_grotesk_800
import com.myfinances.designsystem.generated.resources.jetbrains_mono_400
import com.myfinances.designsystem.generated.resources.jetbrains_mono_500
import com.myfinances.designsystem.generated.resources.jetbrains_mono_600
import com.myfinances.designsystem.generated.resources.jetbrains_mono_700
import org.jetbrains.compose.resources.Font

/** The two vendored font families the theme's text styles are built from. */
data class BiyuyoFontFamilies(val hanken: FontFamily, val mono: FontFamily)

/**
 * Loads the vendored Hanken Grotesk and JetBrains Mono weights into two
 * [FontFamily] instances. `Font(FontResource, ...)` is itself `@Composable`,
 * so the families can only exist inside composition — callers hold the
 * result, it is never a top-level constant.
 *
 * Deliberately not `remember`ed. `Font` being `@Composable` means the families
 * are rebuilt every recomposition no matter what, so any `remember` keyed on
 * them would cache only this two-reference wrapper — after already paying for
 * the thing worth caching. Loading the font bytes is `Font`'s own job, and it
 * memoizes that internally.
 */
@Composable
fun biyuyoFontFamilies(): BiyuyoFontFamilies {
    val hanken = FontFamily(
        Font(Res.font.hanken_grotesk_400, FontWeight.Normal),
        Font(Res.font.hanken_grotesk_500, FontWeight.Medium),
        Font(Res.font.hanken_grotesk_600, FontWeight.SemiBold),
        Font(Res.font.hanken_grotesk_700, FontWeight.Bold),
        Font(Res.font.hanken_grotesk_800, FontWeight.ExtraBold),
    )
    val mono = FontFamily(
        Font(Res.font.jetbrains_mono_400, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_500, FontWeight.Medium),
        Font(Res.font.jetbrains_mono_600, FontWeight.SemiBold),
        Font(Res.font.jetbrains_mono_700, FontWeight.Bold),
    )
    return BiyuyoFontFamilies(hanken = hanken, mono = mono)
}
