package com.myfinances.ui.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormScaffoldingBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a section label shouts its text without the caller shouting it first`() {
        // The uppercasing belongs to the component. A caller that had to pass
        // "NOMBRE" would be storing shouted copy in its string constants,
        // where a translator and a screen reader both lose the real word.
        composeTestRule.setContent {
            BiyuyoTheme { FormSectionLabel(text = "Tipo de cuenta") }
        }

        composeTestRule.onNodeWithText("TIPO DE CUENTA").assertIsDisplayed()
    }

    @Test
    fun `a banner renders its explanation`() {
        val copy = "Categoría del sistema — el nombre y la categoría padre no se pueden modificar."
        composeTestRule.setContent {
            BiyuyoTheme {
                FormBanner(icon = BiyuyoSemanticIcons.destructive, text = copy)
            }
        }

        composeTestRule.onNodeWithText(copy).assertIsDisplayed()
    }

    @Test
    fun `the save bar reports the tap`() {
        var saved = false
        composeTestRule.setContent {
            BiyuyoTheme { PinnedSaveBar(label = "Guardar", onSave = { saved = true }) }
        }

        composeTestRule.onNodeWithText("Guardar").performClick()

        assertEquals(true, saved)
    }

    @Test
    fun `a disabled save bar publishes that it is disabled rather than only looking dimmed`() {
        // A dimmed button that still announces itself as enabled tells a
        // screen-reader user to press something that will do nothing.
        composeTestRule.setContent {
            BiyuyoTheme { PinnedSaveBar(label = "Guardar", onSave = {}, enabled = false) }
        }

        composeTestRule.onNodeWithText("Guardar").assertIsNotEnabled()
    }

    @Test
    fun `an enabled save bar publishes that it is enabled`() {
        composeTestRule.setContent {
            BiyuyoTheme { PinnedSaveBar(label = "Guardar", onSave = {}, enabled = true) }
        }

        composeTestRule.onNodeWithText("Guardar").assertIsEnabled()
    }

    @Test
    fun `a disabled save bar reports nothing when tapped`() {
        var saved = false
        composeTestRule.setContent {
            BiyuyoTheme { PinnedSaveBar(label = "Guardar", onSave = { saved = true }, enabled = false) }
        }

        composeTestRule.onNodeWithText("Guardar").performClick()

        assertEquals(false, saved)
    }
}
