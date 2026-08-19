package com.myfinances.ui.toggle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Both states in ONE frame, deliberately. A switch's whole job is to look
 * different on than off, and two separate goldens could each drift into the
 * other's appearance without either capture looking wrong on its own. Side by
 * side, a regression that collapsed the two is the first thing the eye catches.
 */
@Composable
private fun BothStates() {
    Column(
        modifier = Modifier.padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
    ) {
        BiyuyoSwitch(checked = false, onCheckedChange = {})
        BiyuyoSwitch(checked = true, onCheckedChange = {})
        BiyuyoSwitch(checked = true, onCheckedChange = {}, enabled = false)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoSwitchScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `off on and disabled switches render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { BothStates() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `off on and disabled switches render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { BothStates() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
