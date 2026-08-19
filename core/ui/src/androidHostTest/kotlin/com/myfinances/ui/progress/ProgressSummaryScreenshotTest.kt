package com.myfinances.ui.progress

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
 * All three statuses in one frame, and the exceeded one carrying a percentage
 * past 100. That last pair is the point: the bar has to stop at the end of its
 * track while the label keeps counting, and a golden showing only one status
 * could not tell a clamped bar from a clamped NUMBER.
 */
@Composable
private fun AllStatuses() {
    Column(
        modifier = Modifier.padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
    ) {
        ProgressSummary(
            progress = 0.44f,
            status = ProgressStatus.OnTrack,
            usageLabel = "$96 gastado de $150",
            percentLabel = "44%",
            accent = BiyuyoTheme.colors.primary,
        )
        ProgressSummary(
            progress = 0.94f,
            status = ProgressStatus.Nearing,
            usageLabel = "$470 gastado de $500",
            percentLabel = "94%",
            accent = BiyuyoTheme.colors.primary,
        )
        ProgressSummary(
            progress = 1.28f,
            status = ProgressStatus.Exceeded,
            usageLabel = "$128 gastado de $100",
            percentLabel = "128%",
            accent = BiyuyoTheme.colors.primary,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ProgressSummaryScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `on track nearing and exceeded render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { AllStatuses() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `on track nearing and exceeded render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { AllStatuses() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
