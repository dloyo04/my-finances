package com.nomoney.designsystem.surface

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.LocalNoMoneyColors
import com.nomoney.designsystem.color.NoMoneyColors

/**
 * Resolves the borderless tonal fill for each [SurfaceRole] under the Nothing
 * aesthetic. Cards and modals sit on [NoMoneyColors.surface], floating controls
 * step up to [NoMoneyColors.surfaceVariant], and active selections step up once
 * more to [NoMoneyColors.surface3].
 */
private fun nothingNeutralBackground(role: SurfaceRole, colors: NoMoneyColors): Color =
    when (role) {
        SurfaceRole.Card -> colors.surface.copy(alpha = 0.40f)
        SurfaceRole.Modal -> colors.surface
        SurfaceRole.Dock -> colors.surfaceVariant.copy(alpha = 0.70f)
        SurfaceRole.Button -> colors.surfaceVariant.copy(alpha = 0.70f)
        SurfaceRole.Selection -> colors.surface3.copy(alpha = 0.70f)
    }

/**
 * Maps a [SurfaceRole] to its [SurfaceProfile] for the borderless Nothing
 * tier: zero borders, zero drop shadows, and zero inset highlights. Separation
 * comes purely from tonal elevation (or an explicit caller [tint] such as
 * Signal Red on primary CTAs).
 */
internal fun nothingProfile(
    role: SurfaceRole,
    colors: NoMoneyColors,
    tint: Color?,
): SurfaceProfile = SurfaceProfile(
    background = tint ?: nothingNeutralBackground(role, colors),
    borderColor = Color.Transparent,
    borderWidth = 0.dp,
    highlight = null,
    shadowElevation = 0.dp,
    shadowColor = Color.Transparent,
)

/**
 * The production Nothing OS [SurfaceStyle]: flat, borderless surfaces separated
 * exclusively by tonal elevation, with zero shader or shadow overhead.
 */
object NothingSurfaceStyle : SurfaceStyle {
    @Composable
    override fun surfaceModifier(
        shape: Shape,
        role: SurfaceRole,
        tint: Color?,
    ): Modifier {
        val colors = LocalNoMoneyColors.current
        val profile = nothingProfile(role, colors, tint)
        return Modifier.background(profile.background, shape)
    }
}
