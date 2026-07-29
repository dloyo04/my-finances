package com.myfinances.ui.toggle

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
 * One golden per theme with the AddEntry-style three-option toggle at each
 * selected index, stacked so all thumb-tint states are visible in a single
 * frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SegmentedToggleScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val options = listOf("Ingreso", "Gasto", "Transferencia")

    @Test
    fun `each selected option renders its own tinted thumb in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 0,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.income.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 2,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.transfer.fg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `each selected option renders its own tinted thumb in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 0,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.income.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.expense.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 2,
                        onSelect = {},
                        tint = BiyuyoTheme.semanticColors.transfer.fg,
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
    fun `segmented toggle track switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    SegmentedToggle(options = options, selectedIndex = 0, onSelect = {})
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 0,
                        onSelect = {},
                        style = BiyuyoTheme.surfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
