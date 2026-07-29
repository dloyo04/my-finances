package com.myfinances.ui.amount

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.sp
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
 * One golden per theme with the ~42sp balance readout and the ~46sp input
 * readout stacked together, plus a dedicated golden proving the sign's
 * semantic color flows through from the caller's [amountStyle] —
 * mirroring [com.myfinances.ui.badge.StatusBadgeScreenshotTest]'s
 * same-frame-comparison convention.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AmountDisplayScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the balance and input readout sizes render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    AmountDisplay(symbol = "$", amount = "1,250.00", sign = "+")
                    AmountDisplay(
                        symbol = "$",
                        amount = "1,250.00",
                        sign = "+",
                        amountStyle = BiyuyoTheme.typography.display.copy(fontSize = 46.sp),
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the balance and input readout sizes render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    AmountDisplay(symbol = "$", amount = "1,250.00", sign = "+")
                    AmountDisplay(
                        symbol = "$",
                        amount = "1,250.00",
                        sign = "+",
                        amountStyle = BiyuyoTheme.typography.display.copy(fontSize = 46.sp),
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves the sign's semantic color is carried entirely by the caller's
     * [com.myfinances.ui.amount.AmountDisplay]'s `amountStyle` — this
     * component never hardcodes income/expense color itself.
     */
    @Test
    fun `positive and negative amounts carry their caller-supplied semantic color`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    AmountDisplay(
                        symbol = "$",
                        amount = "1,250.00",
                        sign = "+",
                        amountStyle = BiyuyoTheme.typography.display.copy(
                            color = BiyuyoTheme.semanticColors.income.fg,
                        ),
                    )
                    AmountDisplay(
                        symbol = "$",
                        amount = "42.00",
                        sign = "−",
                        amountStyle = BiyuyoTheme.typography.display.copy(
                            color = BiyuyoTheme.semanticColors.expense.fg,
                        ),
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
