package com.myfinances.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.BiyuyoGlassColors
import com.myfinances.designsystem.color.BiyuyoNavigationAccents
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoGlassColors
import com.myfinances.designsystem.color.darkBiyuyoSemanticColors
import com.myfinances.designsystem.color.darkBiyuyoNavigationAccents
import com.myfinances.designsystem.color.darkCategoryPalette
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoNavigationAccents
import com.myfinances.designsystem.color.lightBiyuyoGlassColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import com.myfinances.designsystem.color.lightCategoryPalette
import com.myfinances.designsystem.dimension.BiyuyoRadii
import com.myfinances.designsystem.dimension.BiyuyoSpacing
import com.myfinances.designsystem.dimension.biyuyoRadii
import com.myfinances.designsystem.dimension.biyuyoSpacing
import com.myfinances.designsystem.motion.BiyuyoMotion
import com.myfinances.designsystem.motion.biyuyoMotion
import com.myfinances.designsystem.shape.BiyuyoShapes
import com.myfinances.designsystem.shape.biyuyoShapes
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.designsystem.surface.TranslucentSurfaceStyle
import com.myfinances.designsystem.typography.BiyuyoTypography
import com.myfinances.designsystem.typography.biyuyoFontFamilies
import com.myfinances.designsystem.typography.biyuyoTypography

private const val REQUIRES_THEME_MESSAGE = "BiyuyoTheme is required"

/**
 * The seven locals selected by a plain light/dark boolean. A silent light
 * default would render a light card in a dark screen — a styling bug
 * diagnosed in the wrong file — so each throws instead of guessing.
 */
val LocalBiyuyoColors = staticCompositionLocalOf<BiyuyoColors> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoSemanticColors = staticCompositionLocalOf<BiyuyoSemanticColors> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoCategoryPalette = staticCompositionLocalOf<List<Color>> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoNavigationAccents = staticCompositionLocalOf<BiyuyoNavigationAccents> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Which of the two themes is in force.
 *
 * Every other token resolves its own light/dark value before it reaches a
 * component, so almost nothing needs this. The exception is the small set of
 * values that are NOT a themed pair — an [com.myfinances.designsystem.color.EntitySwatch]
 * carries one swatch colour plus a light tint and a dark tint, because the user
 * picked the swatch and only the ground behind it follows the theme. Without
 * this, every picker and every row rendering one would take a `darkTheme`
 * boolean threaded down from the screen, which is a parameter the theme
 * already knows the answer to.
 */
val LocalBiyuyoIsDark = staticCompositionLocalOf<Boolean> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoGlassColors = staticCompositionLocalOf<BiyuyoGlassColors> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoSpacing = staticCompositionLocalOf<BiyuyoSpacing> { error(REQUIRES_THEME_MESSAGE) }
val LocalBiyuyoRadii = staticCompositionLocalOf<BiyuyoRadii> { error(REQUIRES_THEME_MESSAGE) }

/** Theme-invariant like spacing and radii — durations and springs do not change with the color scheme. */
val LocalBiyuyoMotion = staticCompositionLocalOf<BiyuyoMotion> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Theme-invariant like spacing and radii — a corner's curve does not change
 * with the color scheme. Derived from [com.myfinances.designsystem.dimension.biyuyoRadii],
 * so the radius numbers keep a single home.
 */
val LocalBiyuyoShapes = staticCompositionLocalOf<BiyuyoShapes> { error(REQUIRES_THEME_MESSAGE) }

/**
 * The default-value factory for [LocalSurfaceStyle], named (rather than an
 * inline lambda at the declaration) so `commonTest` can assert it resolves
 * to [TranslucentSurfaceStyle] without a composition. `CompositionLocal.current`
 * is itself `@Composable` (it reads `currentComposer`), so it cannot be
 * reached from plain `kotlin.test` — this factory function can. Honest
 * limit, unchanged by this refactor: this proves the constant the default
 * resolves to, never `staticCompositionLocalOf`'s provide/read wiring —
 * that stays visual-only.
 *
 * Public: `core/ui-glass`'s degradation fallback needs a way to reach the
 * base tier without naming [TranslucentSurfaceStyle] itself, which stays
 * internal to this module.
 */
fun defaultSurfaceStyle(): SurfaceStyle = TranslucentSurfaceStyle

/**
 * The deliberate exception to the seven `error()` defaults above:
 * translucent genuinely IS the base tier, not a null/stub placeholder, so
 * this default is a real, finished [SurfaceStyle] rather than a thrown
 * error. It still throws indirectly outside `BiyuyoTheme` — the returned
 * [TranslucentSurfaceStyle] reads [LocalBiyuyoGlassColors], which has no
 * safe default of its own — loud rather than silent, and a known,
 * knowingly-accepted consequence rather than an oversight.
 */
val LocalSurfaceStyle: ProvidableCompositionLocal<SurfaceStyle> = staticCompositionLocalOf(::defaultSurfaceStyle)

/**
 * The one dynamic local. [com.myfinances.designsystem.typography.biyuyoFontFamilies]
 * rebuilds its families on every recomposition — `Font(FontResource, ...)` is
 * itself `@Composable`, so this cannot be avoided — and whether the rebuilt
 * [BiyuyoTypography] instances are structurally equal is unobservable from a
 * plain unit test. Under `staticCompositionLocalOf`, an unverified inequality
 * would invalidate the entire subtree on every root recomposition (the root
 * theme toggle sits exactly there); under `compositionLocalOf`, only actual
 * typography readers recompose, regardless of which way that equality bet
 * would have gone. The other seven locals stay static, where static is
 * strictly better.
 */
val LocalBiyuyoTypography = compositionLocalOf<BiyuyoTypography> { error(REQUIRES_THEME_MESSAGE) }

/**
 * Provides all ten design-system locals for [content]. Selects among six
 * literal light/dark pairs (colors, semantic colors, category palette, glass
 * colors) plus the two theme-invariant scales (spacing, radii) and the one
 * dynamic local (typography). No `compose.material3` import anywhere in this
 * module.
 *
 * Deliberately no `remember` around [biyuyoTypography]'s five `TextStyle`
 * allocations: consistency with [com.myfinances.designsystem.typography.biyuyoFontFamilies]'s
 * own committed reasoning against a decorative `remember` is worth more than
 * caching them here.
 *
 * [surfaceStyle] is the swappable seam onto [LocalSurfaceStyle]: flipping
 * glass↔solid for an entire subtree is a one-line change at the call site
 * (`BiyuyoTheme(surfaceStyle = SolidSurfaceStyle) { ... }`), never a
 * per-component edit. Defaults to [TranslucentSurfaceStyle], so every
 * existing no-arg call site keeps its current rendering unchanged.
 */
@Composable
fun BiyuyoTheme(
    // Light is the product default, NOT the system setting. Biyuyo's identity
    // is the pine-on-warm-white palette; dark is a supported alternative, not a
    // peer. Following `isSystemInDarkTheme()` would hand roughly half of users
    // a theme the brand was not designed around, on first launch, silently.
    // A user-facing preference is the shell slice's job.
    darkTheme: Boolean = false,
    surfaceStyle: SurfaceStyle = TranslucentSurfaceStyle,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) darkBiyuyoColors else lightBiyuyoColors
    val semanticColors = if (darkTheme) darkBiyuyoSemanticColors else lightBiyuyoSemanticColors
    val categoryPalette = if (darkTheme) darkCategoryPalette else lightCategoryPalette
    val navigationAccents = if (darkTheme) darkBiyuyoNavigationAccents else lightBiyuyoNavigationAccents
    val glassColors = if (darkTheme) darkBiyuyoGlassColors else lightBiyuyoGlassColors

    val fontFamilies = biyuyoFontFamilies()
    // `colors.onSurface` is passed in so every style arrives pre-colored.
    // `BasicText` (compose.foundation) has no `LocalContentColor`, so a style
    // left at `Color.Unspecified` renders literal BLACK — right by accident in
    // light, invisible in dark. Pre-coloring makes a raw `typography.display`
    // theme-correct by default instead of only when the caller remembers.
    val typography = biyuyoTypography(
        hanken = fontFamilies.hanken,
        mono = fontFamilies.mono,
        contentColor = colors.onSurface,
    )

    CompositionLocalProvider(
        LocalBiyuyoColors provides colors,
        LocalBiyuyoSemanticColors provides semanticColors,
        LocalBiyuyoCategoryPalette provides categoryPalette,
        LocalBiyuyoNavigationAccents provides navigationAccents,
        LocalBiyuyoIsDark provides darkTheme,
        LocalBiyuyoGlassColors provides glassColors,
        LocalBiyuyoSpacing provides biyuyoSpacing,
        LocalBiyuyoRadii provides biyuyoRadii,
        LocalBiyuyoMotion provides biyuyoMotion,
        LocalBiyuyoShapes provides biyuyoShapes(),
        LocalSurfaceStyle provides surfaceStyle,
        LocalBiyuyoTypography provides typography,
        content = content,
    )
}

/**
 * Read-only accessors for the ten locals [BiyuyoTheme] provides, mirroring
 * `MaterialTheme`'s own object-plus-function shape — familiar, not clever.
 * Unreachable by `kotlin.test`: every getter needs an active composition.
 */
object BiyuyoTheme {
    val colors: BiyuyoColors
        @Composable @ReadOnlyComposable get() = LocalBiyuyoColors.current

    val semanticColors: BiyuyoSemanticColors
        @Composable @ReadOnlyComposable get() = LocalBiyuyoSemanticColors.current

    val categoryPalette: List<Color>
        @Composable @ReadOnlyComposable get() = LocalBiyuyoCategoryPalette.current

    val navigationAccents: BiyuyoNavigationAccents
        @Composable @ReadOnlyComposable get() = LocalBiyuyoNavigationAccents.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalBiyuyoIsDark.current

    val glassColors: BiyuyoGlassColors
        @Composable @ReadOnlyComposable get() = LocalBiyuyoGlassColors.current

    val spacing: BiyuyoSpacing
        @Composable @ReadOnlyComposable get() = LocalBiyuyoSpacing.current

    val shapes: BiyuyoShapes
        @Composable @ReadOnlyComposable get() = LocalBiyuyoShapes.current

    val radii: BiyuyoRadii
        @Composable @ReadOnlyComposable get() = LocalBiyuyoRadii.current

    val motion: BiyuyoMotion
        @Composable @ReadOnlyComposable get() = LocalBiyuyoMotion.current

    val surfaceStyle: SurfaceStyle
        @Composable @ReadOnlyComposable get() = LocalSurfaceStyle.current

    val typography: BiyuyoTypography
        @Composable @ReadOnlyComposable get() = LocalBiyuyoTypography.current
}
