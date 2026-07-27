package com.myfinances.uiglass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import com.myfinances.designsystem.defaultSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * The module's public glass surface entry point — the seam slice 3 (and any
 * catalog/sample screen) uses to turn on real liquid glass.
 *
 * Everything the `io.github.kyant0:backdrop` vendor exposes stays behind this
 * file: callers hold a [BiyuyoBackdrop] and a [SurfaceStyle], never a
 * `com.kyant.backdrop.*` type. This keeps `:core:ui-glass` the single place in
 * the app that knows the glass is implemented on that particular library —
 * the same isolation rule every `SurfaceStyle` implementation already follows.
 */

/**
 * An opaque handle to a backdrop the glass tiers read and refract. Obtain one
 * per glass region with [rememberBiyuyoBackdrop], mark the content behind the
 * glass with [biyuyoGlassSource], and hand it to [rememberGlassSurfaceStyle]
 * or [Modifier.liquidGlass]. [layer] is null for combined backdrops, which
 * can be sampled but never used as a capture source.
 */
@Immutable
class BiyuyoBackdrop internal constructor(
    internal val backdrop: Backdrop,
    internal val layer: LayerBackdrop?,
)

/**
 * Remembers a backdrop layer for a glass region. Bind exactly one per screen
 * region: it is the shared source every glass surface in it samples.
 *
 * [backgroundColor] is drawn as an opaque base into the captured layer itself
 * (the Glass Bottom Bar tutorial's step 2): any region the captured content
 * does not cover would otherwise be transparent pixels, which break the effect.
 */
@Composable
fun rememberBiyuyoBackdrop(backgroundColor: Color? = null): BiyuyoBackdrop {
    val layer = if (backgroundColor != null) {
        rememberLayerBackdrop {
            drawRect(backgroundColor)
            drawContent()
        }
    } else {
        rememberLayerBackdrop()
    }
    return remember(layer) { BiyuyoBackdrop(layer, layer) }
}

/**
 * Merges two backdrops into one, so a single glass element refracts both at
 * once — the Glass Slider tutorial's thumb, which must bend the screen
 * background AND the colored track simultaneously. The result is sample-only:
 * it cannot be used with [biyuyoGlassSource].
 */
@Composable
fun rememberCombinedBiyuyoBackdrop(first: BiyuyoBackdrop, second: BiyuyoBackdrop): BiyuyoBackdrop {
    val combined = rememberCombinedBackdrop(first.backdrop, second.backdrop)
    return remember(combined) { BiyuyoBackdrop(combined, layer = null) }
}

/**
 * Marks this content as the layer the glass reads. ORDER MATTERS: chain it
 * BEFORE the drawing you want captured (`Modifier.biyuyoGlassSource(b)
 * .background(...)`) — modifiers earlier in the chain wrap later ones, so
 * only drawing that comes after this call lands in the captured layer.
 */
fun Modifier.biyuyoGlassSource(backdrop: BiyuyoBackdrop): Modifier =
    layerBackdrop(requireNotNull(backdrop.layer) { "A combined backdrop cannot be a glass source" })

/**
 * The public, capability-probed glass [SurfaceStyle] to inject through
 * `BiyuyoTheme(surfaceStyle = ...)`. Resolves to the full, basic, or
 * [fallback] tier per the device's GPU capabilities — see [glassSurfaceStyle].
 * [fallback] defaults to [defaultSurfaceStyle] (the translucent solid base),
 * so devices without the required features degrade instead of losing surfaces.
 */
@Composable
fun rememberGlassSurfaceStyle(
    backdrop: BiyuyoBackdrop,
    fallback: SurfaceStyle = defaultSurfaceStyle(),
): SurfaceStyle = glassSurfaceStyle(backdrop.backdrop, fallback)

/**
 * The standalone liquid-glass modifier for one-off glass pieces (a floating
 * bar, a slider thumb) that are not themed surfaces. Applies the tutorial
 * chain: `vibrancy ⇒ blur ⇒ lens`, with the blur/vibrancy pair skippable
 * (`blurRadius = 0.dp`, the slider thumb's lens-only look).
 *
 * [shape] must be corner-based (`RoundedCornerShape`/`CircleShape`) — the
 * lens requires it, and [refractionHeight] should not exceed the shape's
 * smallest corner radius.
 *
 * [surfaceFill] is the plain readability wash (tutorial: `White 0.5f`);
 * [surfaceTint] is the tinted-glass treatment (`BlendMode.Hue` + wash) for
 * colored glass pieces.
 */
fun Modifier.liquidGlass(
    backdrop: BiyuyoBackdrop,
    shape: Shape,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 32.dp,
    blurRadius: Dp = 4.dp,
    chromaticAberration: Boolean = false,
    surfaceFill: Color? = null,
    surfaceTint: Color? = null,
    // Press-to-scale and other transforms go HERE, not in a graphicsLayer of
    // your own: the Interactive Glass Bottom Bar tutorial shows that an outer
    // graphicsLayer scales the sampled backdrop along with the piece
    // (misplacing it), while drawBackdrop's layerBlock scales only the glass.
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
): Modifier = drawBackdrop(
    backdrop = backdrop.backdrop,
    shape = { shape },
    layerBlock = layerBlock,
    effects = {
        if (blurRadius > 0.dp) {
            vibrancy()
            blur(radius = blurRadius.toPx())
        }
        lens(
            refractionHeight = refractionHeight.toPx(),
            refractionAmount = refractionAmount.toPx(),
            chromaticAberration = chromaticAberration,
        )
    },
    onDrawSurface = {
        if (surfaceFill != null) drawRect(surfaceFill)
        if (surfaceTint != null) {
            drawRect(surfaceTint, blendMode = BlendMode.Hue)
            drawRect(surfaceTint.copy(alpha = 0.75f))
        }
    },
)

/**
 * Diagnostic: reports which glass tier this device resolves to, plus the two
 * capability probes behind that choice. `full` = blur + lens + reflection;
 * `basic` = blur only (no lens/reflection); `fallback` = the solid default.
 * A dev/debug aid for the catalog — not part of the production surface.
 */
@Composable
fun glassTierDiagnostics(): String {
    val renderEffect = isRenderEffectSupported()
    val runtimeShader = isRuntimeShaderSupported()
    val tier = when {
        renderEffect && runtimeShader -> "full"
        renderEffect -> "basic"
        else -> "fallback"
    }
    return "tier=$tier · renderEffect=$renderEffect · runtimeShader=$runtimeShader"
}
