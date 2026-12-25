package com.nomoney.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.nomoney.designsystem.color.NoMoneyColors
import com.nomoney.designsystem.color.NoMoneyNavigationAccents
import com.nomoney.designsystem.color.NoMoneySemanticColors
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneySemanticColors
import com.nomoney.designsystem.color.darkNoMoneyNavigationAccents
import com.nomoney.designsystem.color.darkCategoryPalette
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneyNavigationAccents
import com.nomoney.designsystem.color.lightNoMoneySemanticColors
import com.nomoney.designsystem.color.lightCategoryPalette
import com.nomoney.designsystem.dimension.NoMoneyRadii
import com.nomoney.designsystem.dimension.NoMoneySpacing
import com.nomoney.designsystem.dimension.nomoneyRadii
import com.nomoney.designsystem.dimension.nomoneySpacing
import com.nomoney.designsystem.motion.NoMoneyMotion
import com.nomoney.designsystem.motion.nomoneyMotion
import com.nomoney.designsystem.shape.NoMoneyShapes
import com.nomoney.designsystem.shape.nomoneyShapes
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceStyle
import com.nomoney.designsystem.typography.NoMoneyTypography
import com.nomoney.designsystem.typography.nomoneyFontFamilies
import com.nomoney.designsystem.typography.nomoneyTypography

private const val REQUIRES_THEME_MESSAGE = "NoMoneyTheme is required"

/**
 * The seven locals selected by a plain light/dark boolean. A silent light
 * default would render a light card in a dark screen — a styling bug
 * diagnosed in the wrong file — so each throws instead of guessing.
 */
val LocalNoMoneyColors = staticCompositionLocalOf<NoMoneyColors> { error(REQUIRES_THEME_MESSAGE) }
val LocalNoMoneySemanticColors = staticCompositionLocalOf<NoMoneySemanticColors> { error(REQUIRES_THEME_MESSAGE) }
val LocalNoMoneyCategoryPalette = staticCompositionLocalOf<List<Color>> { error(REQUIRES_THEME_MESSAGE) }
val LocalNoMoneyNavigationAccents = staticCompositionLocalOf<NoMoneyNavigationAccents> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Which of the two themes is in force.
 *
 * Every other token resolves its own light/dark value before it reaches a
 * component, so almost nothing needs this. The exception is the small set of
 * values that are NOT a themed pair — an [com.nomoney.designsystem.color.EntitySwatch]
 * carries one swatch colour plus a light tint and a dark tint, because the user
 * picked the swatch and only the ground behind it follows the theme. Without
 * this, every picker and every row rendering one would take a `darkTheme`
 * boolean threaded down from the screen, which is a parameter the theme
 * already knows the answer to.
 */
val LocalNoMoneyIsDark = staticCompositionLocalOf<Boolean> { error(REQUIRES_THEME_MESSAGE) }
val LocalNoMoneySpacing = staticCompositionLocalOf<NoMoneySpacing> { error(REQUIRES_THEME_MESSAGE) }
val LocalNoMoneyRadii = staticCompositionLocalOf<NoMoneyRadii> { error(REQUIRES_THEME_MESSAGE) }

/** Theme-invariant like spacing and radii — durations and springs do not change with the color scheme. */
val LocalNoMoneyMotion = staticCompositionLocalOf<NoMoneyMotion> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Theme-invariant like spacing and radii — a corner's curve does not change
 * with the color scheme. Derived from [com.nomoney.designsystem.dimension.nomoneyRadii],
 * so the radius numbers keep a single home.
 */
val LocalNoMoneyShapes = staticCompositionLocalOf<NoMoneyShapes> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Default-value factory for [LocalSurfaceStyle], resolving to the borderless
 * Nothing OS [NothingSurfaceStyle].
 */
fun defaultSurfaceStyle(): SurfaceStyle = NothingSurfaceStyle

/**
 * The deliberate exception to the seven `error()` defaults above:
 * translucent genuinely IS the base tier, not a null/stub placeholder, so
 * this default is a real, finished [SurfaceStyle] rather than a thrown
 * error. It still throws indirectly outside `NoMoneyTheme` — the returned
 * [TranslucentSurfaceStyle] reads [LocalNoMoneyGlassColors], which has no
 * safe default of its own — loud rather than silent, and a known,
 * knowingly-accepted consequence rather than an oversight.
 */
val LocalSurfaceStyle: ProvidableCompositionLocal<SurfaceStyle> = staticCompositionLocalOf(::defaultSurfaceStyle)

/**
 * The one dynamic local. [com.nomoney.designsystem.typography.nomoneyFontFamilies]
 * rebuilds its families on every recomposition — `Font(FontResource, ...)` is
 * itself `@Composable`, so this cannot be avoided — and whether the rebuilt
 * [NoMoneyTypography] instances are structurally equal is unobservable from a
 * plain unit test. Under `staticCompositionLocalOf`, an unverified inequality
 * would invalidate the entire subtree on every root recomposition (the root
 * theme toggle sits exactly there); under `compositionLocalOf`, only actual
 * typography readers recompose, regardless of which way that equality bet
 * would have gone. The other seven locals stay static, where static is
 * strictly better.
 */
val LocalNoMoneyTypography = compositionLocalOf<NoMoneyTypography> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Provides all ten design-system locals for [content]. Selects among six
 * literal light/dark pairs (colors, semantic colors, category palette, glass
 * colors) plus the two theme-invariant scales (spacing, radii) and the one
 * dynamic local (typography). No `compose.material3` import anywhere in this
 * module.
 *
 * Deliberately no `remember` around [nomoneyTypography]'s five `TextStyle`
 * allocations: consistency with [com.nomoney.designsystem.typography.nomoneyFontFamilies]'s
 * own committed reasoning against a decorative `remember` is worth more than
 * caching them here.
 *
 * [surfaceStyle] is the swappable seam onto [LocalSurfaceStyle]: flipping
 * glass↔solid for an entire subtree is a one-line change at the call site
 * (`NoMoneyTheme(surfaceStyle = SolidSurfaceStyle) { ... }`), never a
 * per-component edit. Defaults to [TranslucentSurfaceStyle], so every
 * existing no-arg call site keeps its current rendering unchanged.
 */
@Composable
fun NoMoneyTheme(
    // OLED dark is the primary Nothing OS identity; light remains supported via `darkTheme = false`.
    darkTheme: Boolean = true,
    surfaceStyle: SurfaceStyle = NothingSurfaceStyle,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) darkNoMoneyColors else lightNoMoneyColors
    val semanticColors = if (darkTheme) darkNoMoneySemanticColors else lightNoMoneySemanticColors
    val categoryPalette = if (darkTheme) darkCategoryPalette else lightCategoryPalette
    val navigationAccents = if (darkTheme) darkNoMoneyNavigationAccents else lightNoMoneyNavigationAccents

    val fontFamilies = nomoneyFontFamilies()
    val typography = nomoneyTypography(
        hanken = fontFamilies.hanken,
        mono = fontFamilies.mono,
        contentColor = colors.onSurface,
        dotDisplay = fontFamilies.dotDisplay,
    )

    CompositionLocalProvider(
        LocalNoMoneyColors provides colors,
        LocalNoMoneySemanticColors provides semanticColors,
        LocalNoMoneyCategoryPalette provides categoryPalette,
        LocalNoMoneyNavigationAccents provides navigationAccents,
        LocalNoMoneyIsDark provides darkTheme,
        LocalNoMoneySpacing provides nomoneySpacing,
        LocalNoMoneyRadii provides nomoneyRadii,
        LocalNoMoneyMotion provides nomoneyMotion,
        LocalNoMoneyShapes provides nomoneyShapes(),
        LocalSurfaceStyle provides surfaceStyle,
        LocalNoMoneyTypography provides typography,
        content = content,
    )
}

/**
 * Read-only accessors for the ten locals [NoMoneyTheme] provides, mirroring
 * `MaterialTheme`'s own object-plus-function shape — familiar, not clever.
 * Unreachable by `kotlin.test`: every getter needs an active composition.
 */
object NoMoneyTheme {
    val colors: NoMoneyColors
        @Composable @ReadOnlyComposable get() = LocalNoMoneyColors.current

    val semanticColors: NoMoneySemanticColors
        @Composable @ReadOnlyComposable get() = LocalNoMoneySemanticColors.current

    val categoryPalette: List<Color>
        @Composable @ReadOnlyComposable get() = LocalNoMoneyCategoryPalette.current

    val navigationAccents: NoMoneyNavigationAccents
        @Composable @ReadOnlyComposable get() = LocalNoMoneyNavigationAccents.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalNoMoneyIsDark.current

    val spacing: NoMoneySpacing
        @Composable @ReadOnlyComposable get() = LocalNoMoneySpacing.current

    val shapes: NoMoneyShapes
        @Composable @ReadOnlyComposable get() = LocalNoMoneyShapes.current

    val radii: NoMoneyRadii
        @Composable @ReadOnlyComposable get() = LocalNoMoneyRadii.current

    val motion: NoMoneyMotion
        @Composable @ReadOnlyComposable get() = LocalNoMoneyMotion.current

    val surfaceStyle: SurfaceStyle
        @Composable @ReadOnlyComposable get() = LocalSurfaceStyle.current

    val typography: NoMoneyTypography
        @Composable @ReadOnlyComposable get() = LocalNoMoneyTypography.current
}
