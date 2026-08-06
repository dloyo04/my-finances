package com.myfinances.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.BiyuyoGlassColors

/**
 * The surface shadow's color, `rgba(11,31,59,.22)`.
 *
 * KNOWN LIMITATION, not an oversight: this measures a colour distance of 79.9
 * against the light background but only 12.0 against the dark one, so the
 * `dock > card > 0` elevation ladder that [neutralShadowElevation] encodes is
 * ~6.7x weaker in dark. Darkening the shadow does not rescue it — pure black
 * at alpha 0.5 over a near-black background still lands under a distance of 8,
 * i.e. below the perceptible floor. A drop shadow cannot separate a surface
 * from a background that is already almost black; dark themes have to signal
 * elevation with SURFACE LIGHTNESS instead (the `surface` -> `surfaceVariant`
 * -> `surface3` ladder already exists in [BiyuyoColors] for exactly this).
 * Left as-is deliberately: switching elevation models is a design decision,
 * not a constant to retune.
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
 * tier. [SurfaceRole.Button] uses the normal glass base and border while
 * staying flat. Other roles retain their established structural profiles. The
 * `when` is exhaustive so a future role addition fails at compile time.
 */
internal fun translucentProfile(role: SurfaceRole, glass: BiyuyoGlassColors): SurfaceProfile =
    when (role) {
        SurfaceRole.Card -> SurfaceProfile(
            background = glass.glass,
            borderColor = glass.glassBorder,
            borderWidth = surfaceBorderWidth,
            highlight = glass.glassHighlight,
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

        // A selected control sits flush inside its track, so it takes Card's
        // fill without Card's shadow: the tint, not elevation, is what marks
        // it as chosen.
        SurfaceRole.Selection -> SurfaceProfile(
            background = glass.glass,
            borderColor = glass.glassBorder,
            borderWidth = surfaceBorderWidth,
            highlight = null,
            shadowElevation = 0.dp,
            shadowColor = Color.Transparent,
        )

        SurfaceRole.Button -> SurfaceProfile(
            background = glass.glass,
            borderColor = glass.glassBorder,
            borderWidth = surfaceBorderWidth,
            highlight = null,
            shadowElevation = 0.dp,
            shadowColor = Color.Transparent,
        )
    }

/**
 * The neutral (no-tint) opaque background per role for the solid tier: Card,
 * Modal, and Button settle on the base [BiyuyoColors.surface], while Dock and
 * Selection step up to [BiyuyoColors.surfaceVariant].
 */
private fun neutralBackground(role: SurfaceRole, colors: BiyuyoColors): Color =
    when (role) {
        SurfaceRole.Card -> colors.surface
        SurfaceRole.Dock -> colors.surfaceVariant
        SurfaceRole.Modal -> colors.surface
        SurfaceRole.Selection -> colors.surfaceVariant
        SurfaceRole.Button -> colors.surface
    }

/**
 * Each role's neutral shadow elevation for the solid tier, reusing the same
 * calibration constants as [translucentProfile]. Button remains flat; its
 * dedicated profile branch also removes the shadow color.
 */
private fun neutralShadowElevation(role: SurfaceRole): Dp =
    when (role) {
        SurfaceRole.Card -> cardShadowElevation
        SurfaceRole.Dock -> dockShadowElevation
        SurfaceRole.Modal, SurfaceRole.Selection, SurfaceRole.Button -> 0.dp
    }

/**
 * Maps a [SurfaceRole] to its [SurfaceProfile] for the solid (opaque) tier.
 * With no [tint], a historical role gets its neutral fill, a hairline neutral
 * [BiyuyoColors.outline] border and its usual shadow. A non-null [tint]
 * overrides the fill outright and flattens the surface into a plain tinted
 * chip with no border or shadow.
 *
 * [SurfaceRole.Button] always stays flat with a [BiyuyoColors.outline] border,
 * using the caller's tint when present and [BiyuyoColors.surface] otherwise. No
 * solid role carries an inset highlight because that top-edge treatment is a
 * translucency affordance.
 */
internal fun solidProfile(role: SurfaceRole, colors: BiyuyoColors, tint: Color?): SurfaceProfile {
    if (role == SurfaceRole.Button) {
        return SurfaceProfile(
            background = tint ?: colors.surface,
            borderColor = colors.outline,
            borderWidth = surfaceBorderWidth,
            highlight = null,
            shadowElevation = 0.dp,
            shadowColor = Color.Transparent,
        )
    }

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
