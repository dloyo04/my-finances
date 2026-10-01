package com.myfinances.ui.amount

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — no pixels. The figure's size and tint are proven by
 * [AmountEntryFieldScreenshotTest] instead, and the blink by
 * [AmountEntryFieldCaretBlinkTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AmountEntryFieldBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setField(amountText: String, showCaret: Boolean = false) {
        composeTestRule.setContent {
            BiyuyoTheme {
                AmountEntryField(
                    label = "¿Cuánto salió?",
                    currencyLabel = "$",
                    amountText = amountText,
                    placeholder = "0.00",
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                    showCaret = showCaret,
                )
            }
        }
    }

    @Test
    fun `an empty amount shows the zero placeholder next to the currency label`() {
        setField(amountText = "")

        composeTestRule.onNodeWithText("0.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("$").assertIsDisplayed()
    }

    @Test
    fun `a typed amount replaces the placeholder`() {
        setField(amountText = "12.50")

        composeTestRule.onNodeWithText("12.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.00").assertDoesNotExist()
    }

    @Test
    fun `the label reads as the caller wrote it even though it is painted in capitals`() {
        setField(amountText = "")

        composeTestRule.onNodeWithText("¿Cuánto salió?").assertIsDisplayed()
    }

    @Test
    fun `the caret is drawn only while the field asks for it`() {
        setField(amountText = "5", showCaret = true)

        composeTestRule.onNodeWithTag(amountEntryCaretTestTag).assertIsDisplayed()
    }

    @Test
    fun `no caret is drawn when the field does not ask for one`() {
        setField(amountText = "5", showCaret = false)

        composeTestRule.onNodeWithText("5").assertIsDisplayed()
        composeTestRule.onNodeWithTag(amountEntryCaretTestTag).assertDoesNotExist()
    }
}
