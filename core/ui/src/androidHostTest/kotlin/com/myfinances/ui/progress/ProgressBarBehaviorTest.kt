package com.myfinances.ui.progress

import androidx.compose.ui.test.junit4.createComposeRule
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — no pixels. The fill-width difference across
 * progress values is proven by [ProgressBarScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgressBarBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a progress above one does not crash and still renders`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                ProgressBar(progress = 1.5f, tint = BiyuyoTheme.colors.primary)
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `a negative progress does not crash and still renders`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                ProgressBar(progress = -0.2f, tint = BiyuyoTheme.colors.primary)
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `an explicit style and track tint still render`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                ProgressBar(
                    progress = 0.64f,
                    tint = BiyuyoTheme.colors.primary,
                    trackTint = BiyuyoTheme.colors.surfaceVariant,
                    style = SolidSurfaceStyle,
                )
            }
        }

        composeTestRule.waitForIdle()
    }
}
