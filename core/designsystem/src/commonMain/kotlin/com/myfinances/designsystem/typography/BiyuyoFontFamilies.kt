package com.myfinances.designsystem.typography

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.myfinances.designsystem.generated.resources.Res
import com.myfinances.designsystem.generated.resources.dot_display_400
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

/**
 * The three vendored font families the Nothing type scale is built from:
 * dot-matrix display/titles ([dotDisplay]), geometric UI sans ([hanken]), and
 * tabular technical/monetary monospace ([mono]). Git ships SIL OFL fonts;
 * local personal builds can override them via `core/designsystem/local-fonts/`.
 */
data class BiyuyoFontFamilies(
    val dotDisplay: FontFamily,
    val hanken: FontFamily,
    val mono: FontFamily,
)

/**
 * Loads the vendored font weights into three [FontFamily] instances.
 * `Font(FontResource, ...)` is itself `@Composable`, so the families can only
 * exist inside composition — callers hold the result, it is never a top-level
 * constant.
 */
@Composable
fun biyuyoFontFamilies(): BiyuyoFontFamilies {
    // Register the dot-matrix face across common weights so callers overriding
    // `fontWeight` (e.g. `display.copy(fontWeight = FontWeight.SemiBold)`) never
    // fall back to system sans or synthesize smeared faux-bold dots.
    val dotDisplay = FontFamily(
        Font(Res.font.dot_display_400, FontWeight.Normal),
        Font(Res.font.dot_display_400, FontWeight.Medium),
        Font(Res.font.dot_display_400, FontWeight.SemiBold),
        Font(Res.font.dot_display_400, FontWeight.Bold),
    )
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
    return BiyuyoFontFamilies(dotDisplay = dotDisplay, hanken = hanken, mono = mono)
}
