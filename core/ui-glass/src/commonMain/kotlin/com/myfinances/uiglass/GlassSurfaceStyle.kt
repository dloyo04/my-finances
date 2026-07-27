package com.myfinances.uiglass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.myfinances.designsystem.LocalBiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * The blur radius, matching the library's Glass Bottom Bar tutorial. Kept
 * deliberately LIGHT: a heavy blur (the 2a spike's `20px`) smears the backdrop
 * into a uniform frost, leaving the [lens] refraction nothing sharp to bend —
 * which is exactly what reads as glass. A light blur keeps the backdrop legible
 * so the lens can curve it at the edges, the liquid-glass signature. Expressed
 * in [Dp] and converted with `toPx()` at draw time, as the effects take pixels.
 */
private val blurRadius: Dp = 4.dp

/**
 * The refraction pair `lens()` needs to read as a curved glass edge rather
 * than a flat frosted rectangle. These match the library's Glass Bottom Bar
 * tutorial (`lens(16.dp, 32.dp)`) — again in [Dp], not raw pixels, so the
 * refraction is the same physical size on every screen density.
 */
private val lensRefractionHeight: Dp = 16.dp
private val lensRefractionAmount: Dp = 32.dp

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
 * The edge is the library's own [Highlight], not a hand-drawn border, but its
 * OPACITY is driven by the theme's `glassBorder` token — see
 * [highlightFor] for why that has to be the layer alpha and not the style
 * color.
 *
 * `drawBackdrop`'s default `shadow` is left at `Shadow.Default` (the
 * function's own default) rather than overridden. That default builds a
 * `RuntimeShader` that CRASHES under Robolectric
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

        // Tutorial-exact composition (Glass Bottom Bar): ONLY `drawBackdrop`
        // with vibrancy ⇒ blur(4dp) ⇒ lens(16dp, 32dp) plus an `onDrawSurface`
        // readability wash — no extra border, no inset highlight, no depth
        // flag. Those hand-drawn edge layers came from the CSS-mimicking
        // translucent tier and sat exactly on the refraction band, painting
        // over the lens distortion that makes glass read as glass. The
        // library's own highlight/shadow render the edge instead.
        return Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(radius = blurRadius.toPx())
                // Glass guide Rule 4: the refraction band must not be taller
                // than the corner it curves around, or the lens bends geometry
                // that is not there and the corner reads as a discontinuity.
                //
                // Measured against our radii, a flat 16dp OVERSHOOTS four
                // roles: segment 10dp, iconTile 11dp, input 14dp, and every
                // pill (a Capsule's radius is half the short side, ~8dp on a
                // chip). Clamping to half the shortest side fixes the pills and
                // every small control, which are the worst offenders.
                //
                // KNOWN LIMIT: this cannot see a specific corner radius, only
                // the size, so a SHORT-cornered but LARGE surface (a 26dp card)
                // still gets the full 16dp. Fixing that needs the radius plumbed
                // through `SurfaceStyle.surfaceModifier` — a public contract
                // change, so it belongs with the shell slice's per-tier work.
                val maxRefraction = size.minDimension * 0.5f
                lens(
                    refractionHeight = lensRefractionHeight.toPx().coerceAtMost(maxRefraction),
                    refractionAmount = lensRefractionAmount.toPx(),
                )
            },
            highlight = highlightFor(profile.borderColor),
            // The base profile fill carries readability; the tint carries
            // semantics. The `BlendMode.Hue` pass is the glass guide's Rule 7
            // treatment for tinted glass — recolor the backdrop rather than bury
            // it — but be honest about its weight here: `glassTintAlpha` had to
            // be calibrated up to 0.90-0.95 for a brand fill to survive at all
            // (see its KDoc for the measurements), so the Hue pass only shows
            // through in the remaining ~8%. It is the polish, not the mechanism.
            //
            // That is a deliberate trade: a lighter wash renders prettier glass
            // and the WRONG COLOR, and a button and a chip asking for one token
            // then painted two visibly different colors is the worse defect.
            onDrawSurface = {
                drawRect(profile.fill)
                if (tint != null) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = glassTintAlpha(role, glassColors.isDark)))
                }
            },
        )
    }
}

/**
 * Builds the edge [Highlight] from a role's `glassBorder` token, so the rim
 * follows the theme instead of the library's light-background default.
 *
 * WHY THE ALPHA GOES ON [Highlight.alpha] AND NOT ON THE STYLE COLOR: the
 * library only honours `HighlightStyle.color` when no runtime shader is
 * available. `HighlightNode.configurePaint` sets `paint.color` from the style
 * and then immediately calls `paint.setRuntimeShader(shader)` on any
 * shader-capable device, and `HighlightStyle.Default.createShader` uploads
 * `color.copy(alpha = 1f)` — so a dimmed style color is silently discarded on
 * exactly the devices that render the full tier. `Highlight.alpha` is applied
 * to the highlight's own `GraphicsLayer`, which the shader cannot override.
 *
 * WHY THIS SHOWS UP ONLY IN DARK: `HighlightStyle.Default` composites with
 * `BlendMode.Plus`. Additive white over a light backdrop is already near
 * saturation and barely reads; over a near-black one it is the largest
 * possible delta, which is what turns the rim into visual noise. The tutorial
 * never surfaces this because it runs over `Color.White`.
 *
 * The shipped tokens carry the correction: `glassBorder` is 0.72 in light and
 * 0.16 in dark (0.85 / 0.14 for the modal pair), so light is left essentially
 * as-is while dark drops to a whisper.
 */
internal fun highlightFor(borderColor: Color): () -> Highlight {
    val highlight = Highlight(alpha = borderColor.alpha)
    return { highlight }
}
