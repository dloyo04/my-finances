package com.myfinances.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The screen is dumb: it renders an [OnboardingUiState] and reports edits. Every
 * rule about what makes a form valid lives in [OnboardingViewModel] and is
 * tested there, so these tests only prove the wiring — that what the user does
 * reaches the callbacks, and that what the state says reaches the screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun screen(
        state: OnboardingUiState = OnboardingUiState(),
        onFormChange: (OnboardingForm) -> Unit = {},
        onSubmit: () -> Unit = {},
        onContinue: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                OnboardingScreen(
                    state = state,
                    onFormChange = onFormChange,
                    onSubmit = onSubmit,
                    onContinue = onContinue,
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `asks for the account name and the opening balance`() {
        screen()

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_NAME).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.OPENING_BALANCE).assertIsDisplayed()
    }

    @Test
    fun `typing the account name reports the whole form back`() {
        var reported: OnboardingForm? = null
        screen(onFormChange = { reported = it })

        composeTestRule.onNodeWithContentDescription(OnboardingLabels.ACCOUNT_NAME)
            .performTextInput("Cuenta corriente")

        assertEquals("Cuenta corriente", reported?.accountName)
    }

    @Test
    fun `picking a currency reports it`() {
        var reported: OnboardingForm? = null
        screen(onFormChange = { reported = it })

        composeTestRule.onNodeWithText("USD").performClick()

        assertEquals(CurrencyCode("USD"), reported?.baseCurrency)
    }

    @Test
    fun `the submit button is disabled until the form can be submitted`() {
        var submitted = false
        screen(state = OnboardingUiState(), onSubmit = { submitted = true })

        // Scrolled to FIRST: without it the button is below the fold and the
        // tap never lands, which would make this test pass for the wrong reason
        // — it would prove the button is unreachable, not that it is disabled.
        composeTestRule.onNodeWithText(OnboardingLabels.SUBMIT).performScrollTo().performClick()

        assertFalse(submitted, "an incomplete form must not be submittable from the screen either")
    }

    @Test
    fun `a submittable form reaches onSubmit`() {
        var submitted = false
        val ready = OnboardingUiState(
            form = OnboardingForm(
                accountName = "Cuenta",
                openingBalance = "1000",
                baseCurrency = CurrencyCode("USD"),
            ),
        )
        screen(state = ready, onSubmit = { submitted = true })

        composeTestRule.onNodeWithText(OnboardingLabels.SUBMIT).performScrollTo().performClick()

        assertTrue(submitted)
    }

    @Test
    fun `a failed step is named rather than shown as a generic error`() {
        // The whole reason the state keeps `SetupResult.Step` instead of a
        // message: the user needs to know WHAT failed to know what to retry.
        screen(state = OnboardingUiState(failedStep = SetupResult.Step.ACCOUNT))

        composeTestRule.onNodeWithText(
            OnboardingLabels.failureMessage(SetupResult.Step.ACCOUNT),
        ).assertIsDisplayed()
    }

    @Test
    fun `the completed state stops asking for input`() {
        screen(state = OnboardingUiState(step = OnboardingStep.Completed))

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_NAME).assertDoesNotExist()
    }

    @Test
    fun `the completed state offers a way out instead of stranding the user`() {
        // The wizard is a gate in front of the shell. A confirmation screen with
        // no control on it is a dead end, and the app never opens.
        screen(state = OnboardingUiState(step = OnboardingStep.Completed))

        composeTestRule.onNodeWithText(OnboardingLabels.CONTINUE).assertIsDisplayed()
    }

    @Test
    fun `continuing from the completed state is reported`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Completed),
            onContinue = { continued = true },
        )

        // No `performScrollTo` here, unlike the form tests: the completed screen
        // does not scroll, and asking a node with no scrollable parent to scroll
        // fails outright. The test above proves this button is on screen, which
        // is what made the scroll necessary on the form in the first place.
        composeTestRule.onNodeWithText(OnboardingLabels.CONTINUE).performClick()

        assertTrue(continued, "the shell only opens if this tap reaches the caller")
    }

    @Test
    fun `the form has no continue control before setup has run`() {
        // Guards the inverse of the test above: a continue button rendered in
        // both branches would let the user walk past setup without doing it.
        screen()

        composeTestRule.onNodeWithText(OnboardingLabels.CONTINUE).assertDoesNotExist()
    }

    @Test
    fun `the refused amount explains itself on screen`() {
        // "1.500" looks perfectly valid to whoever typed it. Without a message the
        // button simply goes dead and nothing explains why — which reads as a broken
        // app, not a field to fix.
        screen(state = OnboardingUiState(form = OnboardingForm(openingBalance = "1.500")))

        composeTestRule.onNodeWithText(OnboardingLabels.balanceMessage(BalanceProblem.Ambiguous))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `an empty balance is not marked as a mistake`() {
        // A form in progress is not an error. Marking it red before the user has typed
        // anything is scolding them for nothing.
        //
        // Asserted against the RENDERED tree, not against a separately constructed
        // state. The first version of this test built a composition and then walked
        // away from it to inspect a fresh `OnboardingUiState()`, so nothing on screen
        // was ever queried and the name's promise — "not marked" — went unproven.
        screen()

        BalanceProblem.entries.forEach { problem ->
            composeTestRule.onNodeWithText(OnboardingLabels.balanceMessage(problem))
                .assertDoesNotExist()
        }
    }
}
