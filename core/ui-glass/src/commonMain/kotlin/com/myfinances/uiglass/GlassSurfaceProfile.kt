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

        SurfaceRole.Button -> GlassSurfaceProfile(
            fill = glass.glass,
            borderColor = glass.glassBorder,
        )
    }

/**
 * How strongly a role's tint washes over the glass. [SurfaceRole.Selection]
 * pushes past the other roles: a selected chip or active segment must beat
 * its unselected siblings at a glance, while a passive container can let more
 * of the backdrop through.
 *
 * Glass compositing is directional: whatever the wash does not cover is filled
 * by the backdrop, so alpha scales with how far the glass base sits from the
 * tint. That gap is not symmetric between themes:
 *
 * ```
 * light   base L=0.875  vs tint #2E4540 L=0.052  ->  gap 0.823
 * dark    base L=0.027  vs tint #4C7B71 L=0.169  ->  gap 0.142
 * ```
 *
 * The light gap is roughly six times the dark one, so light needs the higher
 * alpha. Their 0.90-0.95 calibration keeps every tinted role close to the
 * requested token while retaining theme-correct glass beneath it. Untinted
 * surfaces skip compositing entirely.
 *
 * [SurfaceRole.Button] shares [Card]/[Dock]/[Modal]'s 0.90-0.92 exactly —
 * it does NOT get a dedicated, weaker CTA alpha. Two earlier attempts both
 * left the primary CTA visibly paler than [FilledButton][com.myfinances.ui.button.FilledButton]
 * (Card role) sitting right next to it in the component catalog: a clear
 * 0.18 wash, then a flat 0.75 "tutorial-matching" wash that was still below
 * Card's 0.90-0.92 floor. A CTA is a hero action; it must never read as
 * LESS saturated than an ordinary filled button on the same screen.
 */
internal fun glassTintAlpha(role: SurfaceRole, isDark: Boolean): Float =
    when (role) {
        SurfaceRole.Selection -> if (isDark) 0.94f else 0.95f
        SurfaceRole.Card, SurfaceRole.Dock, SurfaceRole.Modal, SurfaceRole.Button ->
            if (isDark) 0.90f else 0.92f
    }
