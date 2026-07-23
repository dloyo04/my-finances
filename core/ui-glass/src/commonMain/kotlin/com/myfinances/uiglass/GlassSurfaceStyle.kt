package com.myfinances.uiglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.myfinances.designsystem.LocalBiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.designsystem.surface.topEdgeHighlight

/**
 * `backdrop-filter: blur(20px)`'s radius, carried over unchanged from the
 * verified 2a spike value.
 */
private const val blurRadiusPx = 20f

/** `backdrop-filter: ... saturate(170%)`'s saturation boost. */
private const val saturationBoost = 1.7f

/**
 * The refraction pair `lens()` needs to read as a curved glass edge rather
 * than a flat frosted rectangle — the CSS reference has no equivalent
 * property; these are `backdrop`'s own calibration inputs, carried over from
 * the 2a spike.
 */
private const val lensRefractionHeight = 12f
private const val lensRefractionAmount = 24f

/**
 * A non-null [Color] tint's composite alpha over the resolved glass fill,
 * mirroring `TranslucentSurfaceStyle`'s own `tintOverlayAlpha` calibration
 * constant exactly (same visual budget, same reasoning: a subtle wash, not a
 * fill replacement).
 */
private const val tintOverlayAlpha = 0.35f

/** Card's inset top-edge highlight color, matching the translucent tier's. */
private val cardHighlightColor = Color.White.copy(alpha = 0.5f)

/** The inset highlight's thickness, matching the translucent tier's 1px inset ring. */
private val topEdgeHighlightThickness: Dp = 1.dp

/** All three roles share the same hairline border width, matching the translucent tier's. */
private val surfaceBorderWidth: Dp = 1.dp

/**
 * The full glass tier: real blur + saturation + vibrancy + refraction via
 * `backdrop`'s `Modifier.drawBackdrop`, selected by [selectGlassTier] only
 * when both `isRenderEffectSupported()` and `isRuntimeShaderSupported()` are
 * true. Every element the CSS reference calls `backdrop-filter: blur(20px)
 * saturate(170%)` is here, plus the two effects the CSS cannot express
 * (`vibrancy`, `lens`) that make the blur read as glass rather than a flat
 * frosted rectangle.
 *
 * [backdrop] is a constructor parameter, not read from a `CompositionLocal`:
 * the caller (slice 3, wiring `BiyuyoTheme`) owns exactly one
 * `rememberLayerBackdrop()` for the content behind the glass, and this style
 * is bound to that single instance for its lifetime — the same reason
 * `SurfaceStyle` implementations never reach into ambient state for anything
 * other than [LocalBiyuyoGlassColors].
 *
 * The border and (Card only) [topEdgeHighlight] are drawn the same way the
 * translucent tier draws them, reusing the exact same public modifier and
 * profile shape as `TranslucentSurfaceStyle` — the delta between "translucent"
 * and "full glass" is *only* the `drawBackdrop` blur/saturate/vibrancy/lens
 * chain replacing the translucent tier's plain `background()`, never the
 * border or highlight geometry.
 *
 * `drawBackdrop`'s default `highlight`/`shadow` are left at
 * `Highlight.Default`/`Shadow.Default` (the function's own defaults) rather
 * than overridden — see [com.kyant.backdrop.highlight.Highlight] callers.
 * Those defaults build a `RuntimeShader` that CRASHES under Robolectric
 * (`RuntimeShaderNatives.nativeCreateBuilder`, verified by the 2a spike in
 * `BackdropRobolectricProbeTest`), which is exactly why this style has no
 * `kotlin.test` coverage of its own `surfaceModifier` — only
 * [glassSurfaceProfile]'s pure role mapping is host-tested. Visual proof for
 * this tier is on-device only (Branch A); there is a `@Preview` alongside
 * this file for IDE/on-device inspection, but it does not run under
 * `:core:ui-glass:testAndroidHostTest`.
 */
internal class GlassSurfaceStyle(private val backdrop: Backdrop) : SurfaceStyle {
    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        val glassColors = LocalBiyuyoGlassColors.current
        val profile = glassSurfaceProfile(role, glassColors)
        val fill = if (tint != null) {
            tint.copy(alpha = tintOverlayAlpha).compositeOver(profile.fill)
        } else {
            profile.fill
        }

        var modifier: Modifier = Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(radius = blurRadiusPx)
                colorControls(saturation = saturationBoost)
                vibrancy()
                lens(refractionHeight = lensRefractionHeight, refractionAmount = lensRefractionAmount)
            },
        )

        modifier = modifier.background(fill, shape)

        if (profile.hasHighlight) {
            modifier = modifier.topEdgeHighlight(shape, cardHighlightColor, topEdgeHighlightThickness)
        }

        return modifier.border(surfaceBorderWidth, profile.borderColor, shape)
    }
}
