package com.myfinances.ui.chip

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
 * Content/behavior only — no pixels. The selected-vs-unselected fill
 * difference is proven by [ChipScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChipBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the given label`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                Chip(label = "Groceries", onClick = {})
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
    }

    @Test
    fun `tapping the chip invokes onClick`() {
        var clicked = false
        composeTestRule.setContent {
            BiyuyoTheme {
                Chip(label = "Groceries", onClick = { clicked = true })
            }
        }

        composeTestRule.onNodeWithText("Groceries").performClick()

        assertTrue(clicked)
    }

    @Test
    fun `an explicit style still renders its label`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                Chip(label = "Groceries", selected = true, onClick = {}, style = SolidSurfaceStyle)
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
    }

    @Test
    fun `an explicit tint still renders when selected`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                Chip(
                    label = "Groceries",
                    selected = true,
                    onClick = {},
                    tint = BiyuyoTheme.colors.outline,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
    }
}
