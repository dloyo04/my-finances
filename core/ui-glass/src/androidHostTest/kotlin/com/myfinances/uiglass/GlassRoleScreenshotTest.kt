package com.myfinances.uiglass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SurfaceRole
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The four historical [SurfaceRole] values on the glass tier, in one frame per theme.
 *
 * [GlassBasicSurfaceStyleTest] covers `Card` alone, which left three of the four
 * roles with no pixel evidence at all — and the roles are precisely where this
 * module's decisions live. `glassSurfaceProfile` maps each one to its own fill,
 * border and shadow, and a role silently collapsing onto another's profile is
 * invisible to every behaviour test in the module: they assert that SOME surface
 * modifier was requested, not what it drew.
 *
 * This golden explicitly stays limited to the four historical roles. Button is
 * excluded so adding it cannot silently resize or invalidate every existing
 * screenshot in this suite. Button shares the same 0.90-0.92 primary wash as
 * Card/Dock/Modal (no dedicated, weaker CTA alpha) and is covered by pure
 * profile tests instead.
 *
 * The tinted row preserves the basic tier's previously reviewed 0.35 wash for
 * the four historical roles.
 *
 * The full tier is deliberately absent: it needs shader features Robolectric
 * cannot render, which is why [GlassBasicSurfaceStyleTest] notes it has only a
 * `@Preview` and no golden.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class GlassRoleScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * The four roles side by side over one shared backdrop.
     *
     * The backdrop is a saturated blue rather than the theme background on
     * purpose: glass is a refraction of what is BEHIND it, so a surface captured
     * over its own background colour shows nothing a solid fill would not. A
     * strong, uniform colour makes the per-role fill and border differences
     * legible in the frame.
     */
    @Composable
    private fun RoleRow(darkTheme: Boolean, tint: Color?) {
        BiyuyoTheme(darkTheme = darkTheme) {
            val backdrop = rememberLayerBackdrop()
            Box(
                modifier = Modifier
                    .size(width = 260.dp, height = 80.dp)
                    .layerBackdrop(backdrop)
                    .background(Color(0xFF2F6FB0)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val style = remember(backdrop) { GlassBasicSurfaceStyle(backdrop) }
                val historicalRoles = listOf(
                    SurfaceRole.Card,
                    SurfaceRole.Dock,
                    SurfaceRole.Modal,
                    SurfaceRole.Selection,
                )
                historicalRoles.forEach { role ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .then(
                                style.surfaceModifier(
                                    shape = RoundedCornerShape(16.dp),
                                    role = role,
                                    tint = tint,
                                ),
                            ),
                    )
                }
            }
        }
    }

    @Test
    fun `every role renders its own untinted glass fill in light theme`() {
        composeTestRule.setContent { RoleRow(darkTheme = false, tint = null) }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `every role renders its own untinted glass fill in dark theme`() {
        composeTestRule.setContent { RoleRow(darkTheme = true, tint = null) }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a tinted surface flattens toward the tint in light theme`() {
        // Historical roles intentionally keep the basic tier's reviewed wash.
        composeTestRule.setContent {
            RoleRow(darkTheme = false, tint = Color(0xFF1E6F4C))
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a tinted surface flattens toward the tint in dark theme`() {
        composeTestRule.setContent {
            RoleRow(darkTheme = true, tint = Color(0xFF1E6F4C))
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
