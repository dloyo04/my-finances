package com.myfinances.uiglass

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole

/**
 * One [SurfaceRole]'s resolved render params for the full glass tier: which
 * fill and border tokens it draws.
 *
 * There is deliberately no `hasHighlight` flag. It existed to mirror the
 * translucent tier's INSET top-edge highlight, which this tier does not draw at
 * all — the backdrop library renders the rim itself, and its opacity comes from
 * [borderColor] via `highlightFor`. The flag was computed and unit-tested while
 * being consumed by nobody, which is worse than absent: it read as a supported
 * knob. Pure and internal, structurally identical in spirit to
 * `TranslucentSurfaceStyle`'s own `translucentProfile` mapping in
 * `:core:designsystem` — every *decision* about which role gets which token
 * lives here and is fully `kotlin.test`-reachable; only the actual blur/
 * vibrancy/lens drawing that consumes this is visual-only.
 *
 * There is deliberately no shadow field here: [GlassSurfaceStyle] always
 * reaches for `drawBackdrop`'s own `Shadow.Default`, matching the full tier's
 * "let the backdrop library render its shader-backed shadow" design — unlike
 * the translucent tier, which draws its own `Modifier.shadow`.
 */
internal data class GlassSurfaceProfile(
    val fill: Color,
    val borderColor: Color,
)

/**
 * Maps a [SurfaceRole] to its [GlassSurfaceProfile]. The `when` is
 * exhaustive: a future role addition is a compile error here rather than a
 * silent fallthrough in [GlassSurfaceStyle].
 */
internal fun glassSurfaceProfile(role: SurfaceRole, glass: BiyuyoGlassColors): GlassSurfaceProfile =
    when (role) {
        SurfaceRole.Card -> GlassSurfaceProfile(
            fill = glass.glass,
            borderColor = glass.glassBorder,
        )

        SurfaceRole.Dock -> GlassSurfaceProfile(
            fill = glass.glass,
            borderColor = glass.glassBorder,
        )

        SurfaceRole.Modal -> GlassSurfaceProfile(
            fill = glass.glassModal,
            borderColor = glass.glassModalBorder,
        )

        SurfaceRole.Selection -> GlassSurfaceProfile(
            fill = glass.glass,
            borderColor = glass.glassBorder,
        )
    }

/**
 * How strongly a role's tint washes over the glass. [SurfaceRole.Selection]
 * pushes past the others: a selected chip or active segment must beat its
 * unselected siblings at a glance, while a passive container (a status badge)
 * only labels something and can let more of the backdrop through.
 *
 * Glass compositing is DIRECTIONAL: whatever the wash does not cover is filled
 * in by the backdrop, so the alpha has to scale with how far the glass base
 * sits from the tint being applied. That gap is not symmetric between themes:
 *
 * ```
 * light   base L=0.875  vs tint #2E4540 L=0.052  ->  gap 0.823
 * dark    base L=0.027  vs tint #4C7B71 L=0.169  ->  gap 0.142
 * ```
 *
 * The light gap is roughly SIX TIMES the dark one, so light needs the higher
 * alpha, not the lower one. At the original 0.75 a light-theme brand fill
 * landed 78.7 away from its own token and, worse, 53.5 away from the same
 * token rendered under [SurfaceRole.Selection] — a button and a chip asking
 * for one color and painting two. The dark pair differed by only 4.3.
 *
 * These values close that: every role now lands within ~25 of its token, and
 * button-vs-chip drift drops from 53.5 to under 10.
 *
 * Only surfaces that actually pass a tint are affected — [GlassSurfaceStyle]
 * skips this path entirely for `tint == null`, so untinted glass cards keep
 * their full translucency in both themes.
 */
internal fun glassTintAlpha(role: SurfaceRole, isDark: Boolean): Float =
    when (role) {
        SurfaceRole.Selection -> if (isDark) 0.94f else 0.95f
        SurfaceRole.Card, SurfaceRole.Dock, SurfaceRole.Modal -> if (isDark) 0.90f else 0.92f
    }
