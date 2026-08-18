package com.myfinances.ui.modal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Content and dismissal behavior only — no pixels. The destructive/neutral
 * paint difference is proven by [BiyuyoConfirmDialogScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoConfirmDialogBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setDialog(
        visible: Boolean = true,
        destructive: Boolean = false,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoConfirmDialog(
                    visible = visible,
                    title = "Eliminar presupuesto",
                    message = "Esta acción no se puede deshacer.",
                    confirmLabel = "Eliminar",
                    cancelLabel = "Cancelar",
                    onConfirm = onConfirm,
                    onDismiss = onDismiss,
                    destructive = destructive,
                )
            }
        }
    }

    @Test
    fun `renders its title and message when visible`() {
        setDialog()

        composeTestRule.onNodeWithText("Eliminar presupuesto").assertIsDisplayed()
        composeTestRule.onNodeWithText("Esta acción no se puede deshacer.").assertIsDisplayed()
    }

    @Test
    fun `renders no title when not visible`() {
        setDialog(visible = false)

        composeTestRule.onNodeWithText("Eliminar presupuesto", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `tapping confirm invokes onConfirm`() {
        var confirmed = false
        setDialog(onConfirm = { confirmed = true })

        composeTestRule.onNodeWithText("Eliminar").performClick()

        assertEquals(true, confirmed)
    }

    @Test
    fun `tapping cancel invokes onDismiss`() {
        var dismissed = false
        setDialog(onDismiss = { dismissed = true })

        composeTestRule.onNodeWithText("Cancelar").performClick()

        assertEquals(true, dismissed)
    }

    @Test
    fun `tapping the scrim invokes onDismiss`() {
        var dismissed = false
        setDialog(onDismiss = { dismissed = true })

        composeTestRule.onNodeWithTag(ModalScrimTestTag).performClick()

        assertEquals(true, dismissed)
    }
}
