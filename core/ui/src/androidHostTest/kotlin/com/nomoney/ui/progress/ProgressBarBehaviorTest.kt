package com.nomoney.ui.progress

import androidx.compose.ui.test.junit4.createComposeRule
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.SolidSurfaceStyle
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
            NoMoneyTheme {
                ProgressBar(progress = 1.5f, tint = NoMoneyTheme.colors.primary)
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `a negative progress does not crash and still renders`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                ProgressBar(progress = -0.2f, tint = NoMoneyTheme.colors.primary)
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `an explicit style and track tint still render`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                ProgressBar(
                    progress = 0.64f,
                    tint = NoMoneyTheme.colors.primary,
                    trackTint = NoMoneyTheme.colors.surfaceVariant,
                    style = SolidSurfaceStyle,
                )
            }
        }

        composeTestRule.waitForIdle()
    }
}
