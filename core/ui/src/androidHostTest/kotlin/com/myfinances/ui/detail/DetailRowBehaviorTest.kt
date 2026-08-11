package com.myfinances.ui.detail

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — no pixels. The icon-tile size, text sizes and
 * divider paint are proven by [DetailRowScreenshotTest] instead. The caller
 * formats [DetailRow]'s `value` string (EntryRow/AmountDisplay precedent), so
 * this file never exercises money formatting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DetailRowBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the label and value`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal")
            }
        }

        composeTestRule.onNodeWithText("Cuenta").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banco Principal").assertIsDisplayed()
    }

    @Test
    fun `a null leading renders no leading content`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal", leading = null)
            }
        }

        composeTestRule.onNodeWithText("icono-cuenta").assertDoesNotExist()
    }

    @Test
    fun `a non-null leading renders its content`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                DetailRow(
                    label = "Cuenta",
                    value = "Banco Principal",
                    leading = { BasicText(text = "icono-cuenta") },
                )
            }
        }

        composeTestRule.onNodeWithText("icono-cuenta").assertIsDisplayed()
    }

    @Test
    fun `a null trailing renders no trailing content`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                DetailRow(label = "Categoría", value = "Comida", trailing = null)
            }
        }

        composeTestRule.onNodeWithText("50%").assertDoesNotExist()
    }

    @Test
    fun `a non-null trailing renders its content`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                DetailRow(
                    label = "Categoría",
                    value = "Comida",
                    trailing = { BasicText(text = "50%") },
                )
            }
        }

        composeTestRule.onNodeWithText("50%").assertIsDisplayed()
    }
}
