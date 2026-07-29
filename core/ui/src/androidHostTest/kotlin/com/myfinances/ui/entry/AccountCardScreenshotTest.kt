package com.myfinances.ui.entry

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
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
 * One golden per theme with the ambient (default, glass) card, plus a
 * dedicated golden proving `style` switches the fill tier — mirroring
 * [com.myfinances.ui.chip.ChipScreenshotTest]'s same-frame comparison
 * convention.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AccountCardScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the ambient glass card renders in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                AccountCard(
                    icon = { BasicText(text = "₮") },
                    label = "Binance · USDT",
                    balance = "₮ 1,240.50",
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the ambient glass card renders in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                AccountCard(
                    icon = { BasicText(text = "₮") },
                    label = "Binance · USDT",
                    balance = "₮ 1,240.50",
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the fill tier: the same card, once
     * with the ambient default and once with an explicit
     * [SolidSurfaceStyle], stacked in one frame so a same-frame diff makes
     * the fill difference visible.
     */
    @Test
    fun `card fill switches between the ambient and solid surface style`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Row {
                    AccountCard(
                        icon = { BasicText(text = "₮") },
                        label = "Binance · USDT",
                        balance = "₮ 1,240.50",
                    )
                    AccountCard(
                        icon = { BasicText(text = "₮") },
                        label = "Binance · USDT",
                        balance = "₮ 1,240.50",
                        style = SolidSurfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
