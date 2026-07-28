package com.myfinances.ui.field

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The kit's only text input. Content and callback behavior only — the fill tier
 * is proven by the ambient-style test, and the pixels by a screenshot.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoTextFieldBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders its label`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(value = "", onValueChange = {}, label = "Nombre de la cuenta")
            }
        }

        composeTestRule.onNodeWithText("Nombre de la cuenta").assertIsDisplayed()
    }

    @Test
    fun `renders the current value`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(value = "Cuenta corriente", onValueChange = {}, label = "Cuenta")
            }
        }

        composeTestRule.onNodeWithText("Cuenta corriente").assertIsDisplayed()
    }

    @Test
    fun `typing reports every change`() {
        var typed = ""
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(value = typed, onValueChange = { typed = it }, label = "Cuenta")
            }
        }

        // Targets the FIELD by its accessible name, not the label sibling.
        composeTestRule.onNodeWithContentDescription("Cuenta").performTextInput("Ahorro")

        assertEquals("Ahorro", typed)
    }

    @Test
    fun `the placeholder shows only while the value is empty`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(
                    value = "",
                    onValueChange = {},
                    label = "Saldo",
                    placeholder = "0,00",
                )
            }
        }

        composeTestRule.onNodeWithText("0,00").assertIsDisplayed()
    }

    @Test
    fun `the placeholder gives way to a real value`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(
                    value = "1500",
                    onValueChange = {},
                    label = "Saldo",
                    placeholder = "0,00",
                )
            }
        }

        composeTestRule.onNodeWithText("0,00").assertDoesNotExist()
        composeTestRule.onNodeWithText("1500").assertIsDisplayed()
    }

    @Test
    fun `supporting text is shown when given`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(
                    value = "",
                    onValueChange = {},
                    label = "Saldo",
                    supportingText = "Podés cambiarlo después",
                )
            }
        }

        composeTestRule.onNodeWithText("Podés cambiarlo después").assertIsDisplayed()
    }

    @Test
    fun `an error keeps the field editable rather than locking the user out`() {
        // The trap: styling an error state as disabled. A user who cannot edit
        // the field cannot fix the error either.
        var typed = "mil"
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    label = "Saldo",
                    isError = true,
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Saldo").performTextReplacement("1000")

        assertEquals("1000", typed)
    }

    @Test
    fun `an explicit style still renders the field`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoTextField(
                    value = "",
                    onValueChange = {},
                    label = "Cuenta",
                    style = SolidSurfaceStyle,
                )
            }
        }

        composeTestRule.onNodeWithText("Cuenta").assertIsDisplayed()
    }
}
