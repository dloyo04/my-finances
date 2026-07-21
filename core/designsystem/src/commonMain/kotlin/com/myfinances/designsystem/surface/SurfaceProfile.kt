package com.myfinances.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.BiyuyoGlassColors

/**
 * Card's inset top-edge highlight color, `rgba(255,255,255,.5)`. Card is the
 * only role that carries one — Dock repeats Card's background/border but
 * omits it, and Modal carries neither a highlight nor a shadow.
 */
private val cardHighlight = Color.White.copy(alpha = 0.5f)

/**
 * The surface shadow's color, `rgba(11,31,59,.22)`. Theme-invariant, like
 * the mesh stops: it is numerically equal to the light theme's `onSurface`
 * but kept as its own literal, because the shadow does not change between
 * themes while a token reference to `onSurface` would.
 */
private val shadowColor = Color(red = 11, green = 31, blue = 59).copy(alpha = 0.22f)

/**
 * Card's shadow elevation. A calibration constant derived from the CSS's
 * `10px` y-offset — Compose's single `elevation` parameter drives blur and
 * offset together, so `Modifier.shadow`'s one number can only approximate
 * `0 10px 28px -14px`. Expect this to move once compared side-by-side with
 * the reference screens; only the *invariants* (`dock > card > 0`) are
 * frozen by test, never this literal.
 */
private val cardShadowElevation = 10.dp

/**
 * Dock's shadow elevation, derived the same way from the CSS's `14px`
 * y-offset (`0 14px 30px -12px`, looser than Card's). See [cardShadowElevation].
 */
private val dockShadowElevation = 14.dp

/** All three roles share the same hairline border width. */
private val surfaceBorderWidth = 1.dp

/**
 * One [SurfaceRole]'s resolved visual profile: background, border, optional
 * inset highlight, and optional drop shadow. Pure and internal — every
 * *decision* about which color or elevation a role gets lives here, and is
 * fully `kotlin.test`-reachable; only the drawing that consumes this later
 * is visual-only.
 */
internal data class SurfaceProfile(
    val background: Color,
    val borderColor: Color,
    val borderWidth: Dp,
    val highlight: Color?,
    val shadowElevation: Dp,
    val shadowColor: Color,
)

/**
 * Maps a [SurfaceRole] to its [SurfaceProfile] for the translucent (API 26+)
 * tier. The `when` is exhaustive: a future role addition is a compile error
 * here rather than a silent fallthrough in every implementation that reads
 * this mapping.
 */
internal fun translucentProfile(role: SurfaceRole, glass: BiyuyoGlassColors): SurfaceProfile =
    when (role) {
        SurfaceRole.Card -> SurfaceProfile(
            background = glass.glass,
            borderColor = glass.glassBorder,
            borderWidth = surfaceBorderWidth,
            highlight = cardHighlight,
            shadowElevation = cardShadowElevation,
            shadowColor = shadowColor,
        )

        SurfaceRole.Dock -> SurfaceProfile(
            background = glass.glass,
            borderColor = glass.glassBorder,
            borderWidth = surfaceBorderWidth,
            highlight = null,
            shadowElevation = dockShadowElevation,
            shadowColor = shadowColor,
        )

        SurfaceRole.Modal -> SurfaceProfile(
            background = glass.glassModal,
            borderColor = glass.glassModalBorder,
            borderWidth = surfaceBorderWidth,
            highlight = null,
            shadowElevation = 0.dp,
            shadowColor = Color.Transparent,
        )
    }
