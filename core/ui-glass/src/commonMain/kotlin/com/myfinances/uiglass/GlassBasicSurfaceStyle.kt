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
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.myfinances.designsystem.LocalBiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * `backdrop-filter: blur(20px)`'s radius, carried over unchanged from
 * [GlassSurfaceStyle]'s full tier — the CSS reference's blur radius does not
 * change between tiers, only the effect chain around it does.
 */
private const val blurRadiusPx = 20f

/** `backdrop-filter: ... saturate(170%)`'s saturation boost, same as the full tier. */
private const val saturationBoost = 1.7f

/**
 * A non-null [Color] tint's composite alpha over the resolved glass fill.
 *
 * This NO LONGER matches the full tier, and the divergence is deliberate. The
 * full tier composites its tint over a live refracted backdrop, so its wash has
 * to fight whatever is behind the glass — it ended up theme-aware and much
 * higher (0.90–0.95, see `glassTintAlpha`). This tier composites over an already
 * resolved OPAQUE fill, so there is no backdrop leaking through and no
 * asymmetry to correct: a light 0.35 reads as a tint rather than as paint.
 *
 * Matching the two numbers would make the basic tier look heavier than the tier
 * it degrades from, which is backwards.
 */
private const val tintOverlayAlpha = 0.35f

/** All three roles share the same hairline border width, matching the other tiers. */
private val surfaceBorderWidth: Dp = 1.dp

/**
 * The basic glass tier: API 31-32 devices that support `RenderEffect` but not
 * a runtime shader (see [selectGlassTier]). Real blur + saturation via
 * `backdrop`'s `Modifier.drawPlainBackdrop` — a strict *subset* of
 * [GlassSurfaceStyle]'s effect chain: `blur` and `colorControls` only. No
 * `vibrancy`, no `lens` (both require the runtime shader this tier does not
 * have), and no [com.myfinances.designsystem.surface.topEdgeHighlight] — the
 * reduced-cost tier trades the glass-edge refraction and the Card inset
 * highlight for a plainer, cheaper frosted look, never for a broken one.
 * Fill and border still come from [glassSurfaceProfile], reused unchanged
 * from the full tier: which token each [SurfaceRole] draws does not depend
 * on how expensive the effect chain behind it is.
 *
 * Unlike [GlassSurfaceStyle], this style uses `drawPlainBackdrop` rather than
 * `drawBackdrop` — `drawPlainBackdrop` never builds the `RuntimeShader`-backed
 * `Highlight`/`Shadow` that crashes Robolectric (see
 * `BackdropRobolectricProbeTest`), because it draws effects only, with no
 * highlight/shadow parameters to default. That makes this tier, unlike the
 * full tier, host-renderable: it has a real Roborazzi golden
 * (`GlassBasicSurfaceStyleTest`) instead of being on-device-visual-only.
 *
 * [backdrop] is a constructor parameter, not read from a `CompositionLocal`,
 * for the same reason as [GlassSurfaceStyle]: the caller owns exactly one
 * `rememberLayerBackdrop()` for the content behind the glass.
 */
internal class GlassBasicSurfaceStyle(private val backdrop: Backdrop) : SurfaceStyle {
    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        val glassColors = LocalBiyuyoGlassColors.current
        val profile = glassSurfaceProfile(role, glassColors)
        val fill = if (tint != null) {
            tint.copy(alpha = tintOverlayAlpha).compositeOver(profile.fill)
        } else {
            profile.fill
        }

        var modifier: Modifier = Modifier.drawPlainBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(radius = blurRadiusPx)
                colorControls(saturation = saturationBoost)
            },
        )

        modifier = modifier.background(fill, shape)

        return modifier.border(surfaceBorderWidth, profile.borderColor, shape)
    }
}
