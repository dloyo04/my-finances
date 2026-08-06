package com.myfinances.designsystem.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import com.myfinances.designsystem.LocalBiyuyoGlassColors

/**
 * Draws an additive inset highlight along the top edge of [shape], clipped to
 * that shape. This is deliberately NOT a fused border brush: Card carries a
 * highlight, Dock repeats Card's border but omits the highlight, and Modal
 * carries neither — three independent roles a single gradient-border brush
 * cannot express. `drawContent()` runs first so the
 * highlight sits additively on top of whatever came before it in the
 * modifier chain, mirroring the CSS's own inset-shadow-under-border layering.
 *
 * At rounded corners a straight full-width bar naturally narrows where the
 * path clips it — a chord approximation of the CSS's contour-offset inset
 * shadow, indistinguishable at [thickness] = 1.dp. Calibration, not
 * correctness.
 *
 * Visual-only: no `kotlin.test` reaches the geometry, the clip, or whether
 * this reads as a highlight to the eye. Verified against the Categorias,
 * Reportes and AccountsList reference screens by inspection.
 *
 * Public: `core/ui-glass`'s full glass tier reuses this modifier directly
 * rather than duplicating the geometry — the thickness stays a caller-owned
 * parameter, so no calibration constant leaks across the module boundary.
 */
fun Modifier.topEdgeHighlight(shape: Shape, color: Color, thickness: Dp): Modifier =
    drawWithCache {
        val path = Path().apply {
            addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache))
        }
        val highlightHeight = thickness.toPx()
        onDrawWithContent {
            drawContent()
            clipPath(path) {
                drawRect(color = color, size = Size(size.width, highlightHeight))
            }
        }
    }

/** The inset highlight's thickness, matching the CSS's 1px inset ring. */
private val topEdgeHighlightThickness = Dp(1f)

/**
 * Resolves the translucent background without drawing. An untinted role keeps
 * its profile background; every tinted role composites [historicalTintOverlayAlpha].
 * No longer takes a [SurfaceRole]: Button used to get its own weaker wash
 * (0.18, then 0.75) so the primary CTA would still read as "glass" — but both
 * left it visibly paler than `FilledButton` (Card role) sitting right next to
 * it in the component catalog, on the very same backdrop. A CTA is a hero
 * action; it must never look LESS saturated than an ordinary filled button,
 * so every role now shares one alpha and there is nothing left for a role to
 * branch on.
 */
internal fun translucentBackground(profile: SurfaceProfile, tint: Color?): Color {
    if (tint == null) return profile.background

    return tint.copy(alpha = historicalTintOverlayAlpha).compositeOver(profile.background)
}

/**
 * The translucent (API 26+) surface tier — the base [SurfaceStyle] every
 * screen renders with until the blurred glass tiers are wired in.
 * Complete and standalone for every [SurfaceRole]: no `Build.VERSION`
 * branch, no missing layer when it is the active default.
 *
 * Draws background + border + shadow + optional inset highlight. It does NOT
 * blur or saturate; those effects belong to the glass implementations.
 *
 * Modifier order is load-bearing, matching the CSS's own layering:
 * `shadow` (clip = false, explicitly — see below) → `background` →
 * `topEdgeHighlight` (when present) → `border`.
 *
 * `clip` is passed `false` explicitly rather than left at its default.
 * `Modifier.shadow`'s `clip` parameter defaults to `elevation > 0.dp`, which
 * would silently clip elevated content while leaving flat roles unclipped.
 * `surfaceModifier` decorates; it does not constrain content.
 *
 * The pure [translucentProfile] and [translucentBackground] resolvers keep role
 * and tint decisions host-testable; only the rendered Modifier chain remains
 * visual-only.
 */
internal object TranslucentSurfaceStyle : SurfaceStyle {
    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        val glass = LocalBiyuyoGlassColors.current
        val profile = translucentProfile(role, glass)
        val background = translucentBackground(profile, tint)

        var modifier: Modifier = Modifier
            .shadow(
                elevation = profile.shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = profile.shadowColor,
                spotColor = profile.shadowColor,
            )
            .background(background, shape)

        val highlight = profile.highlight
        if (highlight != null) {
            modifier = modifier.topEdgeHighlight(shape, highlight, topEdgeHighlightThickness)
        }

        return modifier.border(profile.borderWidth, profile.borderColor, shape)
    }
}
