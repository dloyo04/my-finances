package com.nomoney.ui.keypad

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.smallestPhoneViewport
import com.nomoney.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme. The frame is as wide as the smallest phone the app
 * targets rather than as wide as the keypad would like to be, so the twelve
 * keys are captured at the width they actually get on a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NumericKeypadScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the twelve keys render in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                NumericKeypad(
                    onKey = {},
                    backspaceContentDescription = "Borrar",
                    modifier = Modifier.width(smallestPhoneViewport.width - NoMoneyTheme.spacing.md * 2),
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the twelve keys render in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                NumericKeypad(
                    onKey = {},
                    backspaceContentDescription = "Borrar",
                    modifier = Modifier.width(smallestPhoneViewport.width - NoMoneyTheme.spacing.md * 2),
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
