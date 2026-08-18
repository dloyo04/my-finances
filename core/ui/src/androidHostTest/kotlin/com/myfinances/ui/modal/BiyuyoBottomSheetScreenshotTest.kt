package com.myfinances.ui.modal

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One golden per theme with the sheet open over its scrim. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoBottomSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `an open sheet renders its scrim and content in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoBottomSheet(visible = true, onDismiss = {}) {
                    BasicText(text = "Presupuestos", modifier = Modifier.fillMaxWidth().height(80.dp))
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `an open sheet renders its scrim and content in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                BiyuyoBottomSheet(visible = true, onDismiss = {}) {
                    BasicText(text = "Presupuestos", modifier = Modifier.fillMaxWidth().height(80.dp))
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
