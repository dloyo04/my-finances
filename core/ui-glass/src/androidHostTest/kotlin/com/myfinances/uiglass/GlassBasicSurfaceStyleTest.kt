package com.myfinances.uiglass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * [GlassBasicSurfaceStyle] uses `drawPlainBackdrop` (effects only: `blur` +
 * `colorControls`, no highlight/shadow shader), which
 * [BackdropRobolectricProbeTest] already proved draws without crashing under
 * Robolectric — unlike [GlassSurfaceStyle]'s full tier, this one has a real
 * pixel golden, not just a `@Preview`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class GlassBasicSurfaceStyleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `card renders the frosted fill and border in light theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                val backdrop = rememberLayerBackdrop()
                val style = remember(backdrop) { GlassBasicSurfaceStyle(backdrop) }
                val cardModifier = style.surfaceModifier(
                    shape = RoundedCornerShape(16.dp),
                    role = SurfaceRole.Card,
                    tint = null,
                )

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .layerBackdrop(backdrop)
                        .background(Color(0xFF2F6FB0)),
                )
                Box(modifier = Modifier.size(80.dp).then(cardModifier))
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `card renders the frosted fill and border in dark theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = true) {
                val backdrop = rememberLayerBackdrop()
                val style = remember(backdrop) { GlassBasicSurfaceStyle(backdrop) }
                val cardModifier = style.surfaceModifier(
                    shape = RoundedCornerShape(16.dp),
                    role = SurfaceRole.Card,
                    tint = null,
                )

                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .layerBackdrop(backdrop)
                        .background(Color(0xFF2F6FB0)),
                )
                Box(modifier = Modifier.size(80.dp).then(cardModifier))
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
