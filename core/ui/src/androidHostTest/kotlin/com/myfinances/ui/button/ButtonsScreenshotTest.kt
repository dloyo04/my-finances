package com.myfinances.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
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
    fun `filled tonal outlined and text buttons render distinctly in light theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    OutlinedButton(label = "Continue", onClick = {})
                    TextButton(label = "Continue", onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `filled tonal outlined and text buttons render distinctly in dark theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = true) {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    OutlinedButton(label = "Continue", onClick = {})
                    TextButton(label = "Continue", onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
