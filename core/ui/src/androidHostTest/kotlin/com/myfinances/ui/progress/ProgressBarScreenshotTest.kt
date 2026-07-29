package com.myfinances.ui.progress

import androidx.compose.foundation.layout.Column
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
 * One golden per theme with an income-tinted goal bar at 64% and an
 * exceeded expense bar at 100% over a pale track, stacked so both fill
 * states are visible in a single frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ProgressBarScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `income goal and exceeded expense bars render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    ProgressBar(progress = 0.64f, tint = BiyuyoTheme.semanticColors.income.fg)
                    ProgressBar(
                        progress = 1.0f,
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                        trackTint = BiyuyoTheme.semanticColors.expense.bg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `income goal and exceeded expense bars render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    ProgressBar(progress = 0.64f, tint = BiyuyoTheme.semanticColors.income.fg)
                    ProgressBar(
                        progress = 1.0f,
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                        trackTint = BiyuyoTheme.semanticColors.expense.bg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the track's fill tier, mirroring
     * [com.myfinances.ui.chip.ChipScreenshotTest]'s same-frame-comparison
     * convention.
     */
    @Test
    fun `progress bar track switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    ProgressBar(progress = 0.5f, tint = BiyuyoTheme.colors.primary)
                    ProgressBar(
                        progress = 0.5f,
                        tint = BiyuyoTheme.colors.primary,
                        style = BiyuyoTheme.surfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
