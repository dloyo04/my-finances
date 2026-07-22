package com.myfinances.ui.button

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Content/behavior only — no pixels. The visual distinctness between the
 * four variants is proven by [ButtonsScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoButtonBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `disabled button does not invoke onClick when tapped`() {
        var tapped = false
        composeTestRule.setContent {
            BiyuyoTheme {
                FilledButton(label = "Save", onClick = { tapped = true }, enabled = false)
            }
        }

        composeTestRule.onNodeWithText("Save").performClick()

        assertFalse(tapped)
    }

    @Test
    fun `enabled button invokes onClick when tapped`() {
        var tapped = false
        composeTestRule.setContent {
            BiyuyoTheme {
                FilledButton(label = "Save", onClick = { tapped = true })
            }
        }

        composeTestRule.onNodeWithText("Save").performClick()

        assertTrue(tapped)
    }

    @Test
    fun `four variants each render the shared label`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                Column {
                    FilledButton(label = "Continue", onClick = {})
                    TonalButton(label = "Continue", onClick = {})
                    OutlinedButton(label = "Continue", onClick = {})
                    TextButton(label = "Continue", onClick = {})
                }
            }
        }

        composeTestRule.onAllNodesWithText("Continue").assertCountEquals(4)
    }
}
