package com.myfinances.ui.modal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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

private const val alertTitle = "¿Archivar Mercantil?"
private const val alertMessage = "Se moverá a Archivadas. Vas a conservar su historial."
private const val alertConfirm = "Archivar"
private const val alertCancel = "Cancelar"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BiyuyoAlertDialogBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setAlert(
        visible: Boolean = true,
        cancelLabel: String? = alertCancel,
        tone: AlertTone = AlertTone.Caution,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                BiyuyoAlertDialog(
                    visible = visible,
                    icon = BiyuyoSemanticIcons.destructive,
                    title = alertTitle,
                    message = alertMessage,
                    confirmLabel = alertConfirm,
                    onConfirm = onConfirm,
                    onDismiss = onDismiss,
                    cancelLabel = cancelLabel,
                    tone = tone,
                )
            }
        }
    }

    @Test
    fun `renders its title and message when visible`() {
        setAlert()

        composeTestRule.onNodeWithText(alertTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(alertMessage).assertIsDisplayed()
    }

    @Test
    fun `renders nothing when not visible`() {
        setAlert(visible = false)

        composeTestRule.onNodeWithText(alertTitle, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `an acknowledgement offers exactly one action`() {
        // The distinction the whole cancelLabel parameter exists for. An
        // acknowledgement has nothing to decide — "that is your only active
        // account" — and a cancel button beside it would invent a choice the
        // user does not have.
        setAlert(cancelLabel = null, tone = AlertTone.Neutral)

        composeTestRule.onNodeWithText(alertConfirm).assertIsDisplayed()
        composeTestRule.onNodeWithText(alertCancel, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a confirmation offers both actions`() {
        setAlert()

        composeTestRule.onNodeWithText(alertConfirm).assertIsDisplayed()
        composeTestRule.onNodeWithText(alertCancel).assertIsDisplayed()
    }

    @Test
    fun `tapping confirm reports confirm and not dismiss`() {
        // Both callbacks captured, because a wiring that fired onDismiss for
        // everything would still pass a test that only watched onConfirm.
        var confirmed = false
        var dismissed = false
        setAlert(onConfirm = { confirmed = true }, onDismiss = { dismissed = true })

        composeTestRule.onNodeWithText(alertConfirm).performClick()

        assertEquals(true, confirmed)
        assertEquals(false, dismissed)
    }

    @Test
    fun `tapping cancel reports dismiss and not confirm`() {
        var confirmed = false
        var dismissed = false
        setAlert(onConfirm = { confirmed = true }, onDismiss = { dismissed = true })

        composeTestRule.onNodeWithText(alertCancel).performClick()

        assertEquals(true, dismissed)
        assertEquals(false, confirmed)
    }

    @Test
    fun `tapping the scrim dismisses an acknowledgement that has no cancel button`() {
        // Without this the one-action variant would be a trap: no cancel, and
        // if the scrim were inert too there would be no way out but the single
        // action.
        var dismissed = false
        setAlert(cancelLabel = null, tone = AlertTone.Neutral, onDismiss = { dismissed = true })

        composeTestRule.onNodeWithTag(ModalScrimTestTag).performClick()

        assertEquals(true, dismissed)
    }
}
