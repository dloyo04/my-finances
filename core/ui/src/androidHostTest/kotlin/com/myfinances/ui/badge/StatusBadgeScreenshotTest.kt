package com.myfinances.ui.badge

import androidx.compose.ui.graphics.Color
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StatusBadgeScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `status badge with theme derived tint renders in light theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                StatusBadge(text = "Pending")
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `status badge with theme derived tint renders in dark theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = true) {
                StatusBadge(text = "Pending")
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `status badge with explicit tint renders in light theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                StatusBadge(text = "Overdue", tint = Color(0xFFE0654F))
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `status badge with explicit tint renders in dark theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = true) {
                StatusBadge(text = "Overdue", tint = Color(0xFFF0987F))
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
