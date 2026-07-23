package com.myfinances.designsystem.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.myfinances.designsystem.LocalBiyuyoColors

/**
 * The opaque surface tier — the solid alternative to [TranslucentSurfaceStyle],
 * selectable through [com.myfinances.designsystem.LocalSurfaceStyle] with no
 * change to any component that already asks for a [SurfaceStyle]. Draws
 * background + border + shadow only: no blur, no saturation and no top-edge
 * highlight, because none of those are meaningful once the surface is a flat
 * opaque fill.
 *
 * `public`, unlike [TranslucentSurfaceStyle]: a caller needs to *name* this
 * tier to select it (`BiyuyoTheme(surfaceStyle = SolidSurfaceStyle) { ... }`),
 * so it cannot stay `internal` the way the default tier does.
 *
 * Visual-only: no `kotlin.test` reaches a rendered `Modifier` chain. What IS
 * under test is which role gets which profile field and how [tint] changes
 * it — see [solidProfile] and [SolidSurfaceStyleTest].
 */
object SolidSurfaceStyle : SurfaceStyle {
    @Composable
    override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier {
        val colors = LocalBiyuyoColors.current
        val profile = solidProfile(role, colors, tint)

        return Modifier
            .shadow(
                elevation = profile.shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = profile.shadowColor,
                spotColor = profile.shadowColor,
            )
            .background(profile.background, shape)
            .border(profile.borderWidth, profile.borderColor, shape)
    }
}
