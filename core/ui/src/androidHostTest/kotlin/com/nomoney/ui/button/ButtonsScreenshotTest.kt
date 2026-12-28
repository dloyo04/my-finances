package com.nomoney.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme, all key roles stacked together in a single frame.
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
