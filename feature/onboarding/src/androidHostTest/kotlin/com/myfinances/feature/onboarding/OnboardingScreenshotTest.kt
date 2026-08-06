package com.myfinances.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
 * The first-run wizard's six steps, captured as pixels.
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
 * The FIXED viewport is the other half. The data-entry steps scroll, and this
 * screen's one real defect so far was a failure banner that rendered correctly
 * but off-screen after the user tapped a button at the bottom. A capture sized
 * to its own content would have shown that banner happily and caught nothing.
 * A phone-sized frame shows what the user actually sees.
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
        accountCurrency = CurrencyCode("USD"),
        incomeSourceName = "Sueldo",
    )

    private fun capture(state: OnboardingUiState, darkTheme: Boolean = false, scrollToText: String? = null) {
        composeTestRule.setContent {
            OnboardingFrame(darkTheme = darkTheme) {
                OnboardingScreen(
                    state = state,
                    onFormChange = {},
                    onStart = {},
                    onCurrencyContinue = {},
                    onAccountIntroContinue = {},
                    onAccountContinue = {},
                    onSourceIntroContinue = {},
                    onCreateSource = {},
                    onSkipSource = {},
                    onRetry = {},
                    onContinue = {},
                )
            }
        }
        // Both Account and Source grew enough new sections (type grid, balance
        // alert, icon/color pickers) that most of them sit below this frame's
        // fold by default — capturing the unscrolled top would silently miss
        // all of them, the same gap that once let every dark golden in
        // `core/ui` go unrecorded on an unpainted background.
        if (scrollToText != null) {
            composeTestRule.onNodeWithText(scrollToText).performScrollTo()
        }
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the welcome step renders in light theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Welcome))
    }

    @Test
    fun `the welcome step renders in dark theme`() {
        // The mascot card's icon tint comes from `onColorFor(colors.primary)` —
        // `primary` itself changes value between themes, so only a real capture
        // in each theme proves the icon stays legible on both fills.
        capture(OnboardingUiState(step = OnboardingStep.Welcome), darkTheme = true)
    }

    @Test
    fun `the currency step lists all three options with none chosen yet`() {
        capture(OnboardingUiState(step = OnboardingStep.Currency))
    }

    @Test
    fun `the currency step highlights the chosen option`() {
        // Pairs with the golden above: between them they cover both border
        // states `CurrencyOptionRow` draws — selected and unselected.
        capture(OnboardingUiState(step = OnboardingStep.Currency, form = filledForm))
    }

    @Test
    fun `the account intro hand-off card renders in light theme`() {
        capture(OnboardingUiState(step = OnboardingStep.AccountIntro))
    }

    @Test
    fun `the account intro hand-off card renders in dark theme`() {
        capture(OnboardingUiState(step = OnboardingStep.AccountIntro), darkTheme = true)
    }

    @Test
    fun `the empty account step renders in light theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Account))
    }

    @Test
    fun `the empty account step renders in dark theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Account), darkTheme = true)
    }

    @Test
    fun `a filled account step renders with its continue control enabled`() {
        // Pairs with the empty golden above: between them they cover both states
        // of the continue button, which is the one control whose appearance
        // encodes whether the step is valid. Scrolled to the button's own
        // label, which sits below the fold once the form is filled in.
        capture(
            OnboardingUiState(step = OnboardingStep.Account, form = filledForm),
            scrollToText = OnboardingLabels.ACCOUNT_CTA,
        )
    }

    @Test
    fun `the account currency picker's selected row rings in primary not black`() {
        // `AccountCurrencyField` flattens its nested `CurrencyOptionRow`s onto
        // `SolidSurfaceStyle` to avoid nesting a second glass fill inside the
        // panel's own — but untinted, that style's own Card-role drop shadow
        // sat right behind the selection ring, and against `colors.primary`'s
        // own very dark green the two read as a plain black frame instead of
        // a colored one. This expands the picker and captures the SELECTED
        // row so that regression is caught as a pixel diff, not just reasoned
        // about from source.
        composeTestRule.setContent {
            OnboardingFrame {
                OnboardingScreen(
                    state = OnboardingUiState(step = OnboardingStep.Account, form = filledForm),
                    onFormChange = {},
                    onStart = {},
                    onCurrencyContinue = {},
                    onAccountIntroContinue = {},
                    onAccountContinue = {},
                    onSourceIntroContinue = {},
                    onCreateSource = {},
                    onSkipSource = {},
                    onRetry = {},
                    onContinue = {},
                )
            }
        }
        composeTestRule.onNodeWithText(OnboardingLabels.CURRENCY_ROW_LABEL).performScrollTo().performClick()
        // Scrolls to the second option ("Euro") rather than the first: the
        // first option's name text ("Dólar estadounidense") is ambiguous once
        // expanded — it now matches both the collapsed header above AND its
        // own row in the list below. Scrolling to its unselected neighbor
        // instead brings the selected row along with it (they sit right next
        // to each other) while keeping the scroll target unique.
        composeTestRule.onNodeWithText("Euro").performScrollTo()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a refused amount shows its explanation under the field`() {
        // The message is long and the field is mid-step, so this is as much a
        // layout question as a wording one — exactly what a pixel capture
        // answers and a behaviour test cannot. Scrolled to the message itself,
        // which sits below the fold under the balance field.
        capture(
            OnboardingUiState(step = OnboardingStep.Account, form = filledForm.copy(openingBalance = "1.500")),
            scrollToText = OnboardingLabels.balanceMessage(BalanceProblem.Ambiguous),
        )
    }

    @Test
    fun `a negative amount gets its own explanation rather than the separator advice`() {
        capture(
            OnboardingUiState(step = OnboardingStep.Account, form = filledForm.copy(openingBalance = "-5")),
            scrollToText = OnboardingLabels.balanceMessage(BalanceProblem.Negative),
        )
    }

    @Test
    fun `the account step's type grid shows the chosen type filled`() {
        // Scrolled to a cell's OWN label, not the section label above the grid:
        // `performScrollTo` only guarantees its target is visible, not everything
        // after it, and the section label alone left the grid itself cut off
        // below the fold — a capture that looked identical to the empty-form
        // golden and proved nothing about the grid at all.
        capture(
            OnboardingUiState(step = OnboardingStep.Account, form = filledForm),
            scrollToText = OnboardingLabels.accountTypeLabel(filledForm.accountType),
        )
    }

    @Test
    fun `an enabled balance alert reveals its threshold stepper`() {
        capture(
            OnboardingUiState(step = OnboardingStep.Account, form = filledForm.copy(alertEnabled = true)),
            scrollToText = OnboardingLabels.ALERT_THRESHOLD_LABEL,
        )
    }

    @Test
    fun `the source intro hand-off card renders in light theme`() {
        capture(OnboardingUiState(step = OnboardingStep.SourceIntro))
    }

    @Test
    fun `the source intro hand-off card renders in dark theme`() {
        capture(OnboardingUiState(step = OnboardingStep.SourceIntro), darkTheme = true)
    }

    @Test
    fun `the empty source step renders in light theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Source))
    }

    @Test
    fun `the source step's icon and color pickers show the chosen selection`() {
        // Scrolled to the LABEL BELOW the grids, not "Ícono" itself: every icon
        // and color cell is decorative (`contentDescription = null`), so neither
        // grid has a text node `performScrollTo` could target directly, and
        // scrolling to the section label above them left them cut off below the
        // fold the same way the account type grid's own label once did.
        capture(
            OnboardingUiState(
                step = OnboardingStep.Source,
                form = filledForm.copy(incomeSourceIcon = "handshake", incomeSourceColor = "blue"),
            ),
            scrollToText = OnboardingLabels.SOURCE_CONTEXT_LABEL,
        )
    }

    @Test
    fun `the submitting state names what is happening rather than freezing`() {
        // Scrolled to the CTA's own label, which sits in the Source step's
        // footer, past the icon grid, color row and toggle above it.
        capture(
            OnboardingUiState(step = OnboardingStep.Source, form = filledForm, isSubmitting = true),
            scrollToText = OnboardingLabels.SUBMITTING,
        )
    }

    @Test
    fun `a failed step names the cause and shows what already succeeded`() {
        capture(
            OnboardingUiState(
                step = OnboardingStep.Error,
                form = filledForm,
                failedStep = SetupResult.Step.INCOME_SOURCE,
            ),
        )
    }

    @Test
    fun `a failed step renders in dark theme`() {
        capture(
            OnboardingUiState(
                step = OnboardingStep.Error,
                form = filledForm,
                failedStep = SetupResult.Step.BASE_CURRENCY,
            ),
            darkTheme = true,
        )
    }

    @Test
    fun `the completed step renders its confirmation and its way out`() {
        capture(OnboardingUiState(step = OnboardingStep.Completed))
    }

    @Test
    fun `the completed step renders in dark theme`() {
        capture(OnboardingUiState(step = OnboardingStep.Completed), darkTheme = true)
    }
}
