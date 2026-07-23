package com.myfinances.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.BiyuyoColors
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

/**
 * The neutral (no-tint) opaque background per role for the solid tier: Card
 * and Modal both settle on the base [BiyuyoColors.surface], Dock steps up to
 * [BiyuyoColors.surfaceVariant] — the same role split the translucent tier
 * draws from `glass`/`glassModal`, just against opaque tokens instead of
 * glass ones.
 */
private fun neutralBackground(role: SurfaceRole, colors: BiyuyoColors): Color =
    when (role) {
        SurfaceRole.Card -> colors.surface
        SurfaceRole.Dock -> colors.surfaceVariant
        SurfaceRole.Modal -> colors.surface
    }

/**
 * Each role's neutral shadow elevation for the solid tier, reusing the same
 * calibration constants as [translucentProfile] — the solid tier's Card and
 * Dock cast the same shadow the glass tier does; only the fill differs.
 */
private fun neutralShadowElevation(role: SurfaceRole): Dp =
    when (role) {
        SurfaceRole.Card -> cardShadowElevation
        SurfaceRole.Dock -> dockShadowElevation
        SurfaceRole.Modal -> 0.dp
    }

/**
 * Maps a [SurfaceRole] to its [SurfaceProfile] for the solid (opaque) tier.
 * With no [tint], a role gets its neutral fill, a hairline neutral
 * [BiyuyoColors.outline] border and its usual shadow. A non-null [tint]
 * overrides the fill outright (Decision 2: the exact token the caller
 * passes, no alpha derivation) and flattens the surface into a plain tinted
 * chip — no border (it would compete visually with the fill) and no shadow
 * (a tinted chip sits flush with its container, not elevated above it). No
 * role ever carries an inset highlight here: that top-edge highlight is a
 * translucency affordance the opaque tier has no reason to imitate.
 */
internal fun solidProfile(role: SurfaceRole, colors: BiyuyoColors, tint: Color?): SurfaceProfile {
    val isTinted = tint != null

    return SurfaceProfile(
        background = tint ?: neutralBackground(role, colors),
        borderColor = if (isTinted) Color.Transparent else colors.outline,
        borderWidth = surfaceBorderWidth,
        highlight = null,
        shadowElevation = if (isTinted) 0.dp else neutralShadowElevation(role),
        shadowColor = if (isTinted) Color.Transparent else shadowColor,
    )
}
