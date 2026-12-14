package com.nomoney.ui.entry

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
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
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeTestRule.onNodeWithText("−Bs. 640").assertIsDisplayed()
    }

    @Test
    fun `a null subtitle renders nothing`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    subtitle = null,
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertIsDisplayed()
    }

    @Test
    fun `a non-null subtitle renders alongside the title`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    subtitle = "Cash · Today",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                )
            }
        }

        composeTestRule.onNodeWithText("Cash · Today").assertIsDisplayed()
    }

    @Test
    fun `a null onClick renders a non-clickable row`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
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
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").onParent().performClick()

        assertTrue(clicked)
    }

    @Test
    fun `a null badges slot renders no badge content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    badges = null,
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 etiquetas").assertDoesNotExist()
    }

    @Test
    fun `a non-null badges slot renders its content below the subtitle`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                EntryRow(
                    icon = { BasicText(text = "i") },
                    iconContainerColor = null,
                    title = "Groceries",
                    subtitle = "Cash · Today",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    badges = { BasicText(text = "2 etiquetas") },
                )
            }
        }

        composeTestRule.onNodeWithText("2 etiquetas").assertIsDisplayed()
    }
}
