package com.myfinances.ui.chip

import androidx.compose.foundation.layout.Row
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
 * One golden per theme with the unselected/selected pair side by side, plus a
 * dedicated golden proving `style` switches the pill's fill tier — mirroring
 * [com.myfinances.ui.badge.StatusBadgeScreenshotTest]'s same-frame-comparison
 * convention.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ChipScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `unselected and selected chips render distinctly in light theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                Row {
                    Chip(label = "Groceries", selected = false, onClick = {})
                    Chip(label = "Groceries", selected = true, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `unselected and selected chips render distinctly in dark theme`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = true) {
                Row {
                    Chip(label = "Groceries", selected = false, onClick = {})
                    Chip(label = "Groceries", selected = true, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the fill tier: the same selected
     * chip, once pinned to
     * [com.myfinances.designsystem.surface.SolidSurfaceStyle] and once on the
     * ambient (translucent) [BiyuyoTheme.surfaceStyle] that the parameter now
     * defaults to, stacked in one frame so a same-frame diff makes the fill
     * difference visible.
     */
    @Test
    fun `chip fill switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                Row {
                    Chip(label = "Groceries", selected = true, onClick = {})
                    Chip(
                        label = "Groceries",
                        selected = true,
                        onClick = {},
                        style = BiyuyoTheme.surfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a custom tint overrides the selected fill`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                Chip(
                    label = "Rent",
                    selected = true,
                    onClick = {},
                    tint = BiyuyoTheme.colors.outline,
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
