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
 * A non-null [tint]'s composite alpha over the glass background. A
 * calibration constant, not a design token: it keeps the tint readable as a
 * subtle wash rather than replacing the glass tier's own translucency the
 * way [SolidSurfaceStyle] replaces its fill outright. Expect this to move
 * once compared side-by-side with a tinted glass reference screen — only the
 * null path (no composite at all) is frozen by test.
 */
private const val tintOverlayAlpha = 0.35f

/**
 * The translucent (API 26+) surface tier — the base [SurfaceStyle] every
 * screen renders with until the blurred glass tiers are wired in.
 * Complete and standalone for all three [SurfaceRole]s: no `Build.VERSION`
 * branch, no missing layer when it is the active default.
 *
 * Draws background + border + shadow + (Card only) inset highlight. It does
 * NOT blur or saturate — `backdrop-filter: blur(20px) saturate(170%)`
 * belongs to the glass implementations. Stated explicitly because
 * "translucent" and "glass" are easy to conflate when comparing against the
 * CSS reference.
 *
 * Modifier order is load-bearing, matching the CSS's own layering:
 * `shadow` (clip = false, explicitly — see below) → `background` →
 * `topEdgeHighlight` (Card only) → `border`.
 *
 * `clip` is passed `false` explicitly rather than left at its default.
 * `Modifier.shadow`'s `clip` parameter defaults to `elevation > 0.dp`, which
 * would silently clip Card and Dock's content to [shape] while leaving
 * Modal (elevation 0) unclipped — a role-dependent behavior nobody asked
 * for. `surfaceModifier` decorates; it does not constrain content.
 *
 * `internal`: this module's only public surface for consumers is the
 * [SurfaceStyle] interface and [LocalSurfaceStyle] — nothing outside the
 * module needs to name this tier directly.
 *
 * Visual-only: no `kotlin.test` reaches a rendered Modifier chain. What IS
 * under test is which role gets which profile field — see
 * [translucentProfile] and its tests. Compositing a non-null [tint] is
 * likewise visual-only and unreachable from `kotlin.test`: it happens here,
 * inline in the modifier chain, rather than in [translucentProfile] — whose
 * signature and tests stay untouched — because it is a rendering detail of
 * this tier, not a decision about which role gets which profile field.
 */
internal object TranslucentSurfaceStyle : SurfaceStyle {
    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        val glass = LocalBiyuyoGlassColors.current
        val profile = translucentProfile(role, glass)
        val background = if (tint != null) {
            tint.copy(alpha = tintOverlayAlpha).compositeOver(profile.background)
        } else {
            profile.background
        }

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
