package com.myfinances.ui.entry

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Content/behavior only — no pixels. The icon-tile paint and title/amount
 * color pairing are proven by [EntryRowScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EntryRowBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the title and amount`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = BiyuyoTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
        composeTestRule.onNodeWithText("−Bs. 640").assertExists()
    }

    @Test
    fun `a null subtitle renders nothing`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    subtitle = null,
                    amount = "−Bs. 640",
                    amountColor = BiyuyoTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
    }

    @Test
    fun `a non-null subtitle renders alongside the title`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    subtitle = "Cash · Today",
                    amount = "−Bs. 640",
                    amountColor = BiyuyoTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Cash · Today").assertExists()
    }

    @Test
    fun `a null onClick renders a non-clickable row`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = BiyuyoTheme.semanticColors.expense.fg,
                    onClick = null,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").onParent().assertHasNoClickAction()
    }

    @Test
    fun `tapping a clickable row invokes onClick`() {
        var clicked = false
        composeTestRule.setContent {
            BiyuyoTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = BiyuyoTheme.semanticColors.expense.fg,
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").onParent().performClick()

        assertTrue(clicked)
    }
}
