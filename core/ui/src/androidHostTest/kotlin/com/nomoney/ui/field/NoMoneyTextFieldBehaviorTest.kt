package com.nomoney.ui.field

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.SolidSurfaceStyle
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
class NoMoneyTextFieldBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders its label`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(value = "", onValueChange = {}, label = "Nombre de la cuenta")
            }
        }

        composeTestRule.onNodeWithText("Nombre de la cuenta").assertIsDisplayed()
    }

    @Test
    fun `renders the current value`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(value = "Cuenta corriente", onValueChange = {}, label = "Cuenta")
            }
        }

        composeTestRule.onNodeWithText("Cuenta corriente").assertIsDisplayed()
    }

    @Test
    fun `typing reports every change and not only the last one`() {
        // Asserting the final value alone would pass against a field that
        // reported nothing until it lost focus, so the whole sequence is
        // recorded. Two inputs rather than one: a single call commits the
        // string in one go and could never tell the two apart.
        val reported = mutableListOf<String>()
        var typed by mutableStateOf("")
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(
                    value = typed,
                    onValueChange = {
                        typed = it
                        reported += it
                    },
                    label = "Cuenta",
                )
            }
        }

        // Targets the FIELD by its accessible name, not the label sibling.
        composeTestRule.onNodeWithContentDescription("Cuenta").performTextInput("Aho")
        composeTestRule.onNodeWithContentDescription("Cuenta").performTextInput("rro")

        assertEquals(listOf("Aho", "Ahorro"), reported)
        assertEquals("Ahorro", typed)
    }

    @Test
    fun `the placeholder shows only while the value is empty`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(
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
            NoMoneyTheme {
                NoMoneyTextField(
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
            NoMoneyTheme {
                NoMoneyTextField(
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
            NoMoneyTheme {
                NoMoneyTextField(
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
    fun `showLabel false hides the visible label but keeps it as the field's accessible name`() {
        // The falsifier this scenario exists for: a caller drawing its own
        // heading above the field must not leave the box itself unreachable
        // to a screen reader, so the label stays the accessible name either
        // way — only the drawn text goes away.
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(
                    value = "",
                    onValueChange = {},
                    label = "Nombre de la categoría",
                    showLabel = false,
                )
            }
        }

        composeTestRule.onNodeWithText("Nombre de la categoría").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Nombre de la categoría").assertIsDisplayed()
    }

    @Test
    fun `an explicit style still renders the field`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyTextField(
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
