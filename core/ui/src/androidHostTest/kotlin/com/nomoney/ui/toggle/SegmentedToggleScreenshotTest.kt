package com.nomoney.ui.toggle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.smallestPhoneViewport
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.ui.ScreenshotFrame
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
                        tint = NoMoneyTheme.semanticColors.income.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        tint = NoMoneyTheme.semanticColors.expense.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 2,
                        onSelect = {},
                        tint = NoMoneyTheme.semanticColors.transfer.fg,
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
                        tint = NoMoneyTheme.semanticColors.income.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        tint = NoMoneyTheme.semanticColors.expense.fg,
                    )
                    SegmentedToggle(
                        options = options,
                        selectedIndex = 2,
                        onSelect = {},
                        tint = NoMoneyTheme.semanticColors.transfer.fg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the track's fill tier, mirroring
     * [com.nomoney.ui.chip.ChipScreenshotTest]'s same-frame-comparison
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
                        style = NoMoneyTheme.surfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    private val iconOptions = listOf(
        SegmentedOption(label = "Ingreso", icon = NoMoneySemanticIcons.income),
        SegmentedOption(label = "Gasto", icon = NoMoneySemanticIcons.expense),
        SegmentedOption(label = "Transferir", icon = NoMoneySemanticIcons.transfer),
    )

    /**
     * The toggle the entry form draws: every type selected in turn in its own
     * colour, then the locked state the edit form shows. The last two rows have
     * the same selection and differ only in `enabled`, so the fade that marks a
     * locked toggle is the one thing that separates them in the frame.
     *
     * Drawn on the opaque tier: the default tier washes the thumb to about a
     * third of its strength, which hides whether the label reads on it.
     */
    @Composable
    private fun IconToggleStates(darkTheme: Boolean) {
        NoMoneyTheme(darkTheme = darkTheme, surfaceStyle = SolidSurfaceStyle) {
            IconToggleRows()
        }
    }

    @Composable
    private fun IconToggleRows() {
        val semantic = NoMoneyTheme.semanticColors
        Column(
            modifier = Modifier.width(smallestPhoneViewport.width - NoMoneyTheme.spacing.md * 2),
            verticalArrangement = Arrangement.spacedBy(NoMoneyTheme.spacing.md),
        ) {
            SegmentedToggle(options = iconOptions, selectedIndex = 0, onSelect = {}, tint = semantic.income.fg)
            SegmentedToggle(options = iconOptions, selectedIndex = 1, onSelect = {}, tint = semantic.expense.fg)
            SegmentedToggle(options = iconOptions, selectedIndex = 2, onSelect = {}, tint = semantic.transfer.fg)
            SegmentedToggle(options = iconOptions, selectedIndex = 1, onSelect = {}, tint = semantic.expense.fg)
            SegmentedToggle(
                options = iconOptions,
                selectedIndex = 1,
                onSelect = {},
                tint = semantic.expense.fg,
                enabled = false,
            )
        }
    }

    @Test
    fun `the icon toggle renders each type tint and a locked state in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame { IconToggleStates(darkTheme = false) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the icon toggle renders each type tint and a locked state in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { IconToggleStates(darkTheme = true) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
