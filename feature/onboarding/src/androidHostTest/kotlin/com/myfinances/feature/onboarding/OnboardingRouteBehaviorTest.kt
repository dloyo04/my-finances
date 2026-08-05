package com.myfinances.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.onboarding.domain.SetupResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/**
 * The container half of the feature.
 *
 * Its two neighbours are already covered — [OnboardingScreen] by its own behavior
 * tests and [OnboardingViewModel] by tests that need no Compose tree. What no
 * other test touches is the seam BETWEEN them, and that seam is the one that
 * opens the app: a route that renders the screen but never reports completion
 * leaves the user on a confirmation they cannot leave.
 *
 * The ViewModel is passed explicitly rather than resolved through Koin. The
 * default argument going through `koinViewModel()` is proven by
 * `:androidApp`'s graph test; what belongs here is the wiring, without a
 * container to start.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingRouteBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Unconfined: this test drives the wizard through a real submission, and the
    // assertions are about what the screen shows once it settles, not about the
    // instants in between.
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun route(
        result: SetupResult = SetupResult.Success,
        onFinished: () -> Unit = {},
    ) {
        val viewModel = OnboardingViewModel(runSetup = { result })
        composeTestRule.setContent {
            BiyuyoTheme { OnboardingRoute(onFinished = onFinished, viewModel = viewModel) }
        }
        composeTestRule.waitForIdle()
    }

    /**
     * Walks Welcome -> Currency -> AccountIntro -> Account -> SourceIntro, the
     * way a user would — tapping through both hand-off cards, not just the two
     * real forms.
     */
    private fun walkToSourceIntro() {
        composeTestRule.onNodeWithText(OnboardingLabels.WELCOME_CTA).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("USD").performClick()
        composeTestRule.onNodeWithText(OnboardingLabels.CURRENCY_CTA).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_INTRO_CTA).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription(OnboardingLabels.ACCOUNT_NAME)
            .performTextInput("Cuenta corriente")
        composeTestRule.onNodeWithContentDescription(OnboardingLabels.OPENING_BALANCE)
            .performTextInput("1000")
        // Scrolled to: the button is now the last item in the step's own
        // scrolling content (see `StepScaffold`), not a separate fixed area.
        composeTestRule.onNodeWithText(OnboardingLabels.ACCOUNT_CTA).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `opens on the welcome step`() {
        route()

        composeTestRule.onNodeWithText(OnboardingLabels.WELCOME_TITLE).assertIsDisplayed()
    }

    @Test
    fun `a successful setup reaches the confirmation`() {
        route()

        walkToSourceIntro()
        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SKIP).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(OnboardingLabels.DONE_TITLE).assertIsDisplayed()
    }

    @Test
    fun `continuing from the confirmation is what opens the app`() {
        // The whole reason this file exists. Everything upstream can be correct
        // and the user still never leaves the wizard if this hand-off is not
        // connected.
        var finished = false
        route(onFinished = { finished = true })

        walkToSourceIntro()
        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SKIP).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(OnboardingLabels.DONE_CTA).performClick()

        assertTrue(finished, "the shell only opens if the route reports completion")
    }

    @Test
    fun `a failed setup moves to the Error step with the reason named`() {
        route(result = SetupResult.FailedAt(SetupResult.Step.ACCOUNT))

        walkToSourceIntro()
        composeTestRule.onNodeWithText(OnboardingLabels.SOURCE_INTRO_SKIP).performClick()
        composeTestRule.waitForIdle()

        // `assertIsDisplayed`, not `assertExists`: the first version of this test
        // used the weaker one and passed while the message sat off-screen above
        // the fold, which is exactly the bug a user would report as "the button
        // does nothing".
        composeTestRule.onNodeWithText(
            OnboardingLabels.failureMessage(SetupResult.Step.ACCOUNT),
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(OnboardingLabels.DONE_TITLE).assertDoesNotExist()
    }
}
