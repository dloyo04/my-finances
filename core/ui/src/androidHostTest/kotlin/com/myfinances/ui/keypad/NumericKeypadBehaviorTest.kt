package com.myfinances.ui.keypad

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Content/behavior only — no pixels. The key chrome is proven by
 * [NumericKeypadScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NumericKeypadBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val backspaceLabel = "Borrar"

    private fun setKeypad(onKey: (KeypadKey) -> Unit) {
        composeTestRule.setContent {
            BiyuyoTheme {
                NumericKeypad(onKey = onKey, backspaceContentDescription = backspaceLabel)
            }
        }
    }

    @Test
    fun `tapping 7 then the decimal point then backspace emits those keys in order`() {
        val keys = mutableListOf<KeypadKey>()
        setKeypad { keys += it }

        composeTestRule.onNodeWithText("7").performClick()
        composeTestRule.onNodeWithText(".").performClick()
        composeTestRule.onNodeWithContentDescription(backspaceLabel).performClick()

        assertEquals(listOf(KeypadKey.Digit(7), KeypadKey.Decimal, KeypadKey.Backspace), keys)
    }

    @Test
    fun `every digit key emits its own digit`() {
        val keys = mutableListOf<KeypadKey>()
        setKeypad { keys += it }

        (0..9).forEach { digit ->
            composeTestRule.onNodeWithText(digit.toString()).performClick()
        }

        val expected: List<KeypadKey> = (0..9).map { KeypadKey.Digit(it) }
        assertEquals(expected, keys)
    }

    @Test
    fun `all twelve keys are displayed`() {
        setKeypad {}

        (0..9).forEach { digit ->
            composeTestRule.onNodeWithText(digit.toString()).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText(".").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(backspaceLabel).assertIsDisplayed()
    }

    @Test
    fun `the keypad offers no text input so the system keyboard has nothing to attach to`() {
        setKeypad {}

        composeTestRule.onNodeWithText("5").assertIsDisplayed()
        composeTestRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `a digit key rejects a value outside zero to nine`() {
        assertFailsWith<IllegalArgumentException> { KeypadKey.Digit(10) }
        assertFailsWith<IllegalArgumentException> { KeypadKey.Digit(-1) }
    }
}
