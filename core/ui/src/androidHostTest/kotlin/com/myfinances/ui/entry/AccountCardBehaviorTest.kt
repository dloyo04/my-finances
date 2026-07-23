package com.myfinances.ui.entry

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Content/behavior only — no pixels. The glass-vs-solid fill difference is
 * proven by [AccountCardScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccountCardBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the label and balance`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                AccountCard(
                    icon = { BasicText(text = "i") },
                    label = "Binance · USDT",
                    balance = "₮ 1,240.50",
                )
            }
        }

        composeTestRule.onNodeWithText("Binance · USDT").assertExists()
        composeTestRule.onNodeWithText("₮ 1,240.50").assertExists()
    }

    @Test
    fun `tapping the card invokes onClick`() {
        var clicked = false
        composeTestRule.setContent {
            BiyuyoTheme {
                AccountCard(
                    icon = { BasicText(text = "i") },
                    label = "Binance · USDT",
                    balance = "₮ 1,240.50",
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Binance · USDT").performClick()

        assertTrue(clicked)
    }

    @Test
    fun `an explicit style still renders its content`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                AccountCard(
                    icon = { BasicText(text = "i") },
                    label = "Binance · USDT",
                    balance = "₮ 1,240.50",
                    style = SolidSurfaceStyle,
                )
            }
        }

        composeTestRule.onNodeWithText("Binance · USDT").assertExists()
    }
}
