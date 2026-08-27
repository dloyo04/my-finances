package com.myfinances.ui.form

import androidx.compose.ui.test.assertIsDisplayed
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormTopBarBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the close glyph is always present and fires onClose`() {
        var closed = false
        composeTestRule.setContent {
            BiyuyoTheme {
                FormTopBar(
                    title = "Nueva categoría",
                    onClose = { closed = true },
                    closeContentDescription = "Cerrar",
                )
            }
        }

        // Displayed, not merely present: half of what this test claims is that
        // the exit is ALWAYS there, and a glyph rendered off-screen exists
        // while being unreachable.
        composeTestRule.onNodeWithContentDescription("Cerrar")
            .assertIsDisplayed()
            .performClick()

        assertEquals(true, closed)
    }

    @Test
    fun `the title renders exactly what the caller passed`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                FormTopBar(
                    title = "Editar categoría",
                    onClose = {},
                    closeContentDescription = "Cerrar",
                )
            }
        }

        composeTestRule.onNodeWithText("Editar categoría").assertIsDisplayed()
    }

    @Test
    fun `no save affordance renders when onSave is null`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                FormTopBar(
                    title = "Nueva categoría",
                    onClose = {},
                    closeContentDescription = "Cerrar",
                    onSave = null,
                    saveContentDescription = "Guardar categoría",
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Guardar categoría").assertDoesNotExist()
    }

    @Test
    fun `the save affordance stays present and tappable even while the form is invalid`() {
        // The affordance is ALWAYS present once onSave exists — it changes
        // TINT, not presence — so this must hold for both saveEnabled values,
        // not only the enabled one.
        var saved = false
        composeTestRule.setContent {
            BiyuyoTheme {
                FormTopBar(
                    title = "Nueva categoría",
                    onClose = {},
                    closeContentDescription = "Cerrar",
                    onSave = { saved = true },
                    saveEnabled = false,
                    saveContentDescription = "Guardar categoría",
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Guardar categoría").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Guardar categoría").performClick()

        assertEquals(true, saved)
    }
}
