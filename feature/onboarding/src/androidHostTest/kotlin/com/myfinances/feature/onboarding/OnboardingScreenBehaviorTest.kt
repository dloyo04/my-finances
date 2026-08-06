package com.myfinances.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult
import androidx.compose.ui.unit.dp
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
 * rule about what makes a step valid lives in [OnboardingUiState] and is tested
 * there without a Compose tree, so these tests only prove the wiring — that what
 * the user does on each of the six steps reaches the right callback, and that
 * what the state says reaches the screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val validForm = OnboardingForm(
        accountName = "Cuenta corriente",
        openingBalance = "1000",
        baseCurrency = CurrencyCode("USD"),
        accountCurrency = CurrencyCode("USD"),
    )

    private var expectedFooterBottomPadding = 0.dp

    private fun screen(
        state: OnboardingUiState = OnboardingUiState(),
        onFormChange: (OnboardingForm) -> Unit = {},
        onStart: () -> Unit = {},
        onCurrencyContinue: () -> Unit = {},
        onAccountIntroContinue: () -> Unit = {},
        onAccountContinue: () -> Unit = {},
        onSourceIntroContinue: () -> Unit = {},
        onCreateSource: () -> Unit = {},
        onSkipSource: () -> Unit = {},
        onRetry: () -> Unit = {},
        onContinue: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                expectedFooterBottomPadding = BiyuyoTheme.spacing.xxl
                OnboardingScreen(
                    state = state,
                    onFormChange = onFormChange,
                    onStart = onStart,
                    onCurrencyContinue = onCurrencyContinue,
                    onAccountIntroContinue = onAccountIntroContinue,
                    onAccountContinue = onAccountContinue,
                    onSourceIntroContinue = onSourceIntroContinue,
                    onCreateSource = onCreateSource,
                    onSkipSource = onSkipSource,
                    onRetry = onRetry,
                    onContinue = onContinue,
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    // --- Welcome ---

    @Test
    fun `the welcome step greets before asking for anything`() {
        screen(state = OnboardingUiState(step = OnboardingStep.Welcome))

        composeTestRule.onNodeWithText(OnboardingLabels.WELCOME_TITLE).assertIsDisplayed()
    }

    @Test
    fun `starting from welcome is reported`() {
        var started = false
        screen(state = OnboardingUiState(step = OnboardingStep.Welcome), onStart = { started = true })

        composeTestRule.onNodeWithText(OnboardingLabels.WELCOME_CTA).assertIsDisplayed().performClick()

        assertTrue(started)
    }

    @Test
    fun `the welcome CTA stays anchored to the useful root bottom`() {
        screen(state = OnboardingUiState(step = OnboardingStep.Welcome))

        val rootBottom = composeTestRule.onRoot().getUnclippedBoundsInRoot().bottom
        val ctaBottom = composeTestRule.onNodeWithText(OnboardingLabels.WELCOME_CTA)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
            .bottom

        assertEquals(expectedFooterBottomPadding, rootBottom - ctaBottom)
    }

    // --- Currency ---

    @Test
    fun `the currency step lists all three onboarding currencies`() {
        // Scrolled to: three rows plus the headline and subtitle above them
        // overflow the step's content area, so the last row starts below the
        // fold — the same reason the account step's balance message needs it.
        screen(state = OnboardingUiState(step = OnboardingStep.Currency))

        onboardingCurrencyOptions.forEach { option ->
            composeTestRule.onNodeWithText(option.name).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `picking a currency reports it`() {
        var reported: OnboardingForm? = null
        screen(state = OnboardingUiState(step = OnboardingStep.Currency), onFormChange = { reported = it })

        composeTestRule.onNodeWithText("USD").performClick()

        assertEquals(CurrencyCode("USD"), reported?.baseCurrency)
    }

    @Test
    fun `the currency step's continue control is disabled until a currency is chosen`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Currency, form = OnboardingForm(baseCurrency = null)),
            onCurrencyContinue = { continued = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.CURRENCY_CTA).performScrollTo().performClick()

        assertFalse(continued, "an unset currency must not be walkable past from the screen either")
    }

    @Test
    fun `the currency step's continue control fires once a currency is chosen`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Currency, form = validForm),
            onCurrencyContinue = { continued = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.CURRENCY_CTA).performScrollTo().performClick()

        assertTrue(continued)
    }

    // --- Account intro (hand-off card) ---

    @Test
    fun `the account intro card names the step and what comes next`() {
        screen(state = OnboardingUiState(step = OnboardingStep.AccountIntro))

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_INTRO_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_INTRO_SUBTITLE).assertIsDisplayed()
    }

    @Test
    fun `continuing from the account intro card is reported`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.AccountIntro),
            onAccountIntroContinue = { continued = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_INTRO_CTA).assertIsDisplayed().performClick()

        assertTrue(continued)
    }

    // --- Account ---

    @Test
    fun `the account step asks for the account name and the opening balance`() {
        // Scrolled to: the form's own field spacing pushes the second field
        // below the fold by default.
        screen(state = OnboardingUiState(step = OnboardingStep.Account))

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_NAME).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.OPENING_BALANCE).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `typing the account name reports the whole form back`() {
        var reported: OnboardingForm? = null
        screen(state = OnboardingUiState(step = OnboardingStep.Account), onFormChange = { reported = it })

        composeTestRule.onNodeWithContentDescription(OnboardingLabels.ACCOUNT_NAME)
            .performTextInput("Cuenta corriente")

        assertEquals("Cuenta corriente", reported?.accountName)
    }

    @Test
    fun `the account step's continue control is disabled until the account fields are valid`() {
        var continued = false
        screen(state = OnboardingUiState(step = OnboardingStep.Account), onAccountContinue = { continued = true })

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_CTA).performScrollTo().performClick()

        assertFalse(continued, "an incomplete account must not be walkable past from the screen either")
    }

    @Test
    fun `the account step's continue control fires once the account fields are valid`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Account, form = validForm),
            onAccountContinue = { continued = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_CTA).performScrollTo().performClick()

        assertTrue(continued)
    }

    @Test
    fun `the refused amount explains itself on screen`() {
        // "1.500" looks perfectly valid to whoever typed it. Without a message the
        // button simply goes dead and nothing explains why — which reads as a broken
        // app, not a field to fix.
        screen(
            state = OnboardingUiState(
                step = OnboardingStep.Account,
                form = validForm.copy(openingBalance = "1.500"),
            ),
        )

        composeTestRule.onNodeWithText(OnboardingLabels.balanceMessage(BalanceProblem.Ambiguous))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `an empty balance is not marked as a mistake`() {
        // A form in progress is not an error. Marking it red before the user has typed
        // anything is scolding them for nothing. Asserted against the RENDERED tree —
        // a version of this test once built a composition and inspected a separately
        // constructed state instead, which proved nothing was ever queried on screen.
        screen(state = OnboardingUiState(step = OnboardingStep.Account))

        BalanceProblem.entries.forEach { problem ->
            composeTestRule.onNodeWithText(OnboardingLabels.balanceMessage(problem)).assertDoesNotExist()
        }
    }

    // --- Source intro (hand-off card) ---

    @Test
    fun `the source intro card names the step as optional and what comes next`() {
        // `SOURCE_STEP_LABEL`'s "· opcional" caption belonged to this hand-off
        // card, not the real form — `FuenteIngresoEdit.dc.html` never had it.
        screen(state = OnboardingUiState(step = OnboardingStep.SourceIntro))

        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SUBTITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SKIP).assertIsDisplayed()
    }

    @Test
    fun `continuing from the source intro card is reported`() {
        var continued = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.SourceIntro),
            onSourceIntroContinue = { continued = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_CTA).assertIsDisplayed().performClick()

        assertTrue(continued)
    }

    @Test
    fun `skipping from the source intro card is always available and is reported`() {
        var skipped = false
        screen(state = OnboardingUiState(step = OnboardingStep.SourceIntro), onSkipSource = { skipped = true })

        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SKIP).performClick()

        assertTrue(skipped)
    }

    // --- Source ---

    @Test
    fun `the source step's create control is disabled with a blank name`() {
        var created = false
        screen(state = OnboardingUiState(step = OnboardingStep.Source), onCreateSource = { created = true })

        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_CTA).performScrollTo().performClick()

        assertFalse(created, "a blank income source name must not be creatable from the screen either")
    }

    @Test
    fun `typing the income source name reports the whole form back`() {
        var reported: OnboardingForm? = null
        screen(state = OnboardingUiState(step = OnboardingStep.Source), onFormChange = { reported = it })

        composeTestRule.onNodeWithContentDescription(OnboardingLabels.INCOME_SOURCE).performTextInput("Sueldo")

        assertEquals("Sueldo", reported?.incomeSourceName)
    }

    @Test
    fun `the source step's create control fires once a name exists`() {
        var created = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Source, form = validForm.copy(incomeSourceName = "Sueldo")),
            onCreateSource = { created = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_CTA).performScrollTo().performClick()

        assertTrue(created)
    }

    // --- Error ---

    @Test
    fun `the error step names what failed`() {
        screen(
            state = OnboardingUiState(step = OnboardingStep.Error, failedStep = SetupResult.Step.ACCOUNT),
        )

        composeTestRule.onNodeWithText(OnboardingLabels.failureMessage(SetupResult.Step.ACCOUNT)).assertIsDisplayed()
    }

    @Test
    fun `every failure step has its own message`() {
        // A `when` that falls back to a default would silently give three steps
        // the same text the day a fourth is added.
        val messages = SetupResult.Step.entries.map { OnboardingLabels.failureMessage(it) }

        assertEquals(messages.size, messages.toSet().size, "two steps share a message: $messages")
    }

    @Test
    fun `the error step shows what already succeeded`() {
        screen(
            state = OnboardingUiState(
                step = OnboardingStep.Error,
                form = validForm,
                failedStep = SetupResult.Step.INCOME_SOURCE,
            ),
        )

        composeTestRule.onNodeWithText(OnboardingLabels.CATEGORIES_DONE).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_DONE).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.currencyDone("USD")).assertIsDisplayed()
    }

    @Test
    fun `retrying from the error step is reported`() {
        var retried = false
        screen(
            state = OnboardingUiState(step = OnboardingStep.Error, failedStep = SetupResult.Step.ACCOUNT),
            onRetry = { retried = true },
        )

        composeTestRule.onNodeWithText(OnboardingLabels.ERROR_RETRY).assertIsDisplayed().performClick()

        assertTrue(retried)
    }

    // --- Completed ---

    @Test
    fun `the completed step stops asking for input`() {
        screen(state = OnboardingUiState(step = OnboardingStep.Completed))

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_NAME).assertDoesNotExist()
    }

    @Test
    fun `the completed step offers a way out instead of stranding the user`() {
        // The wizard is a gate in front of the shell. A confirmation screen with
        // no control on it is a dead end, and the app never opens.
        screen(state = OnboardingUiState(step = OnboardingStep.Completed))

        composeTestRule.onNodeWithText(OnboardingLabels.DONE_CTA).assertIsDisplayed()
    }

    @Test
    fun `continuing from the completed step is reported`() {
        var continued = false
        screen(state = OnboardingUiState(step = OnboardingStep.Completed), onContinue = { continued = true })

        // No `performScrollTo` here, unlike the scrolling data-entry steps: the
        // completed step does not scroll, and asking a node with no scrollable
        // parent to scroll fails outright.
        composeTestRule.onNodeWithText(OnboardingLabels.DONE_CTA).assertIsDisplayed().performClick()

        assertTrue(continued, "the shell only opens if this tap reaches the caller")
    }

    @Test
    fun `the completed step has no continue control before setup has run`() {
        // Guards the inverse of the test above: a continue button rendered on
        // every step would let the user walk past setup without doing it.
        screen(state = OnboardingUiState(step = OnboardingStep.Welcome))

        composeTestRule.onNodeWithText(OnboardingLabels.DONE_CTA).assertDoesNotExist()
    }
}
