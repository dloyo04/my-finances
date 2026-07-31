package com.myfinances.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A calibration, not a token: it approximates the smallest phone this app targets
 * — a 360 dp-wide compact window with roughly 560 dp of height left once the
 * status and navigation bars are gone. There is no token because no visual value
 * on any screen should ever be this number; it exists only so a capture is bound
 * by a VIEWPORT rather than by its own content, which is what makes anything
 * below the fold count as hidden.
 */
private val phoneViewport = DpSize(width = 360.dp, height = 560.dp)

/**
 * The first screen a user ever sees, captured as pixels.
 *
 * A duplicate of `core/ui`'s `ScreenshotFrame` rather than a reuse of it: test
 * source sets are not published, so a consumer module cannot import another
 * module's test code. Fifteen duplicated lines is the cheaper side of that
 * trade against a dedicated test-fixtures module — the day a fourth module wants
 * this, that stops being true.
 *
 * The two things it adds over the `core/ui` original both matter here:
 *
 * `BiyuyoTheme` paints no background of its own, so without the explicit fill a
 * dark-theme capture renders light-on-light against the host window and proves
 * nothing. That is not a hypothetical — it invalidated all eight of `core/ui`'s
 * dark goldens.
 *
 * The FIXED viewport is the other half. This screen scrolls, and its one real
 * defect so far was a failure banner that rendered correctly but off-screen
 * after the user tapped a button at the bottom. A capture sized to its own
 * content would have shown that banner happily and caught nothing. A phone-sized
 * frame shows what the user actually sees.
 */
@Composable
private fun OnboardingFrame(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(phoneViewport)
                .background(BiyuyoTheme.colors.background),
        ) {
            content()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class OnboardingScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val filledForm = OnboardingForm(
        accountName = "Cuenta corriente",
        openingBalance = "1.250,00",
        baseCurrency = CurrencyCode("USD"),
        incomeSourceName = "Sueldo",
    )

    private fun capture(state: OnboardingUiState, darkTheme: Boolean = false) {
        composeTestRule.setContent {
            OnboardingFrame(darkTheme = darkTheme) {
                OnboardingScreen(
                    state = state,
                    onFormChange = {},
                    onSubmit = {},
                    onContinue = {},
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty form on first launch renders in light theme`() {
        capture(OnboardingUiState())
    }

    @Test
    fun `the empty form on first launch renders in dark theme`() {
        capture(OnboardingUiState(), darkTheme = true)
    }

    @Test
    fun `a filled form renders with its submit control enabled`() {
        // Pairs with the empty golden above: between them they cover both states
        // of the submit button, which is the one control whose appearance encodes
        // whether the form is valid.
        capture(OnboardingUiState(form = filledForm))
    }

    @Test
    fun `a failed step renders its banner above the fields`() {
        // The banner has to be legible against the destructive foreground colour
        // AND positioned where the user will see it. Only a pixel capture inside
        // a real viewport can show both at once.
        capture(OnboardingUiState(form = filledForm, failedStep = SetupResult.Step.ACCOUNT))
    }

    @Test
    fun `a failed step renders its banner in dark theme`() {
        // `semanticColors.destructive.fg` is theme-directional. A red that reads
        // on white can vanish on near-black, and no behaviour test can tell.
        capture(
            OnboardingUiState(form = filledForm, failedStep = SetupResult.Step.BASE_CURRENCY),
            darkTheme = true,
        )
    }

    @Test
    fun `the submitting state names what is happening rather than freezing`() {
        capture(OnboardingUiState(form = filledForm, isSubmitting = true))
    }

    @Test
    fun `the completed screen renders its confirmation and its way out`() {
        capture(OnboardingUiState(step = OnboardingStep.Completed))
    }

    @Test
    fun `the completed screen renders in dark theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Completed), darkTheme = true)
    }

    @Test
    fun `a refused amount shows its explanation under the field`() {
        // The message is long and the field is mid-form, so this is as much a layout
        // question as a wording one — exactly what a pixel capture answers and a
        // behaviour test cannot.
        capture(OnboardingUiState(form = filledForm.copy(openingBalance = "1.500")))
    }

    @Test
    fun `a negative amount gets its own explanation rather than the separator advice`() {
        capture(OnboardingUiState(form = filledForm.copy(openingBalance = "-5")))
    }
}
