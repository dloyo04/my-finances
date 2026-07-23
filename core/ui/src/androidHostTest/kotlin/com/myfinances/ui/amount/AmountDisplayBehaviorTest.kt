package com.myfinances.ui.amount

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — no pixels. The size and sign-color story is proven
 * by [AmountDisplayScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AmountDisplayBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a null sign renders the amount with no sign glyph`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                AmountDisplay(symbol = "$", amount = "1,250.00", sign = null)
            }
        }

        composeTestRule.onAllNodesWithText("1,250.00").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("+1,250.00").assertCountEquals(0)
    }

    @Test
    fun `a non-null sign is glued onto the amount`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                AmountDisplay(symbol = "$", amount = "1,250.00", sign = "+")
            }
        }

        composeTestRule.onAllNodesWithText("+1,250.00").assertCountEquals(1)
    }

    @Test
    fun `the negative sign glyph flows through untouched`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                // U+2212 MINUS SIGN, the same glyph `MoneySign.NEGATIVE` uses.
                AmountDisplay(symbol = "$", amount = "42.00", sign = "−")
            }
        }

        composeTestRule.onAllNodesWithText("−42.00").assertCountEquals(1)
    }

    @Test
    fun `the currency symbol renders alongside the amount`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                AmountDisplay(symbol = "$", amount = "99.00")
            }
        }

        composeTestRule.onAllNodesWithText("$").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("99.00").assertCountEquals(1)
    }
}
