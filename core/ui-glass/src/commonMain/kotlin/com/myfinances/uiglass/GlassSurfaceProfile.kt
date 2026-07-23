package com.myfinances.uiglass

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoGlassColors
import com.myfinances.designsystem.surface.SurfaceRole

/**
 * One [SurfaceRole]'s resolved render params for the full glass tier: which
 * fill/border token it draws and whether it carries the inset top-edge
 * highlight. Pure and internal, structurally identical in spirit to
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
    val hasHighlight: Boolean,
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
            hasHighlight = true,
        )

        SurfaceRole.Dock -> GlassSurfaceProfile(
            fill = glass.glass,
            borderColor = glass.glassBorder,
            hasHighlight = false,
        )

        SurfaceRole.Modal -> GlassSurfaceProfile(
            fill = glass.glassModal,
            borderColor = glass.glassModalBorder,
            hasHighlight = false,
        )
    }
