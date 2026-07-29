package com.myfinances.ui.chip

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import com.myfinances.designsystem.surface.SolidSurfaceStyle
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
            ScreenshotFrame {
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
            ScreenshotFrame(darkTheme = true) {
                Row {
                    Chip(label = "Groceries", selected = false, onClick = {})
                    Chip(label = "Groceries", selected = true, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the fill tier: the same selected chip,
     * once pinned to [SolidSurfaceStyle] and once left on the ambient
     * (translucent) style the parameter defaults to, stacked in one frame so a
     * same-frame diff makes the fill difference visible.
     *
     * The pin is what carries the test. An earlier version passed
     * `BiyuyoTheme.surfaceStyle` to one chip and nothing to the other — but
     * `BiyuyoTheme.surfaceStyle` IS `LocalSurfaceStyle.current`, which is
     * exactly what the parameter already defaults to, so the frame held one
     * chip drawn twice and could never have shown a difference.
     */
    @Test
    fun `chip fill switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Row {
                    Chip(
                        label = "Groceries",
                        selected = true,
                        onClick = {},
                        style = SolidSurfaceStyle,
                    )
                    Chip(label = "Groceries", selected = true, onClick = {})
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a custom tint overrides the selected fill`() {
        composeTestRule.setContent {
            ScreenshotFrame {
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
