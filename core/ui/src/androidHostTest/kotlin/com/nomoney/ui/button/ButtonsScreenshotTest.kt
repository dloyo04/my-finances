package com.nomoney.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.ScreenshotFrame
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme, all four variants stacked together — the spec's
 * "each renders a visually distinct treatment" scenario is a same-frame
 * comparison, so a single screenshot proves it more directly than four
 * separate ones would.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ButtonsScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `primary secondary destructive text and disabled buttons render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    DestructiveButton(label = "Eliminar", onClick = {})
                    TextButton(label = "Ver detalles", onClick = {})
                    FilledButton(label = "Guardar", onClick = {}, enabled = false)
                    HeaderCreatePill(label = "Crear", onClick = {})
                    CompactActionButton(label = "Transferir", onClick = {})
                    CompactActionButton(label = "Aportar", role = CompactActionRole.Primary, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `primary secondary destructive text and disabled buttons render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    DestructiveButton(label = "Eliminar", onClick = {})
                    TextButton(label = "Ver detalles", onClick = {})
                    FilledButton(label = "Guardar", onClick = {}, enabled = false)
                    HeaderCreatePill(label = "Crear", onClick = {})
                    CompactActionButton(label = "Transferir", onClick = {})
                    CompactActionButton(label = "Aportar", role = CompactActionRole.Primary, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the fill tier: the same `Filled`
     * variant, once pinned to [SolidSurfaceStyle] and once on the ambient
     * (translucent) [NoMoneyTheme.surfaceStyle] that the parameter now defaults
     * to, stacked in one frame so a same-frame diff makes the fill difference
     * visible.
     */
    @Test
    fun `filled button is stable across solid and ambient surface styles`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    FilledButton(label = "Continue", onClick = {}, style = SolidSurfaceStyle)
                    FilledButton(label = "Continue", onClick = {}, style = NoMoneyTheme.surfaceStyle)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
