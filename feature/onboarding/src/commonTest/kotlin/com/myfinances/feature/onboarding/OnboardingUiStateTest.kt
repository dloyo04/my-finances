package com.myfinances.feature.onboarding

import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The pure, Compose-free half of [OnboardingUiState] — the per-step gates and
 * the Error step's "what already succeeded" summary. None of this touches a
 * Compose tree or a ViewModel, so it lives in `commonTest` and runs on every
 * KMP target the same way [OnboardingLabelsTest] does.
 */
class OnboardingUiStateTest {

    private val validForm = OnboardingForm(
        accountName = "Cuenta corriente",
        openingBalance = "1000",
        baseCurrency = CurrencyCode("USD"),
        accountCurrency = CurrencyCode("USD"),
    )

    @Test
    fun `currencyStepValid is false until a currency is chosen`() {
        assertFalse(OnboardingUiState(form = OnboardingForm(baseCurrency = null)).currencyStepValid)
        assertTrue(OnboardingUiState(form = OnboardingForm(baseCurrency = CurrencyCode("USD"))).currencyStepValid)
    }

    @Test
    fun `accountStepValid requires a name and a clean balance`() {
        assertFalse(
            OnboardingUiState(form = validForm.copy(accountName = "  ")).accountStepValid,
            "a blank name must block the step",
        )
        assertFalse(
            OnboardingUiState(form = validForm.copy(openingBalance = "-5")).accountStepValid,
            "a negative balance must block the step, not just warn about it",
        )
        assertTrue(OnboardingUiState(form = validForm).accountStepValid)
    }

    @Test
    fun `formIsValid is true only on the SourceIntro Source and Error steps`() {
        // Pins the guard `finishSetup` depends on: dropping the `step` clause is
        // exactly the regression a completed wizard resubmitting used to be.
        // SourceIntro is included because its own "Saltar por ahora" runs setup
        // without ever visiting the real Source form.
        val steps = OnboardingStep.entries
        steps.forEach { step ->
            val state = OnboardingUiState(step = step, form = validForm)
            val expected = step == OnboardingStep.SourceIntro ||
                step == OnboardingStep.Source ||
                step == OnboardingStep.Error
            assertEquals(expected, state.formIsValid, "step $step should read formIsValid=$expected")
        }
    }

    @Test
    fun `formIsValid is false while a submission is already in flight`() {
        val state = OnboardingUiState(step = OnboardingStep.Source, form = validForm, isSubmitting = true)

        assertFalse(state.formIsValid)
    }

    @Test
    fun `completedStepLabels is empty with no failure`() {
        assertEquals(emptyList(), OnboardingUiState().completedStepLabels)
    }

    @Test
    fun `completedStepLabels lists only what ran before the failure`() {
        val failedAtAccount = OnboardingUiState(form = validForm, failedStep = SetupResult.Step.ACCOUNT)
        assertEquals(
            listOf(OnboardingLabels.CATEGORIES_DONE),
            failedAtAccount.completedStepLabels,
            "ACCOUNT failing means only CATEGORY_SEED ran first",
        )

        val failedAtCompletion = OnboardingUiState(
            form = validForm.copy(incomeSourceName = "Sueldo"),
            failedStep = SetupResult.Step.COMPLETION,
        )
        assertEquals(
            listOf(
                OnboardingLabels.CATEGORIES_DONE,
                OnboardingLabels.ACCOUNT_DONE,
                OnboardingLabels.currencyDone("USD"),
                OnboardingLabels.SOURCE_DONE,
            ),
            failedAtCompletion.completedStepLabels,
        )
    }

    @Test
    fun `completedStepLabels never claims a skipped income source was saved`() {
        // The nuance a naive "everything before COMPLETION succeeded" reading
        // would miss: nothing was ever typed, so nothing was ever saved, and a
        // chip saying otherwise would be wrong the same way a misordered balance
        // message once was.
        val state = OnboardingUiState(
            form = validForm.copy(incomeSourceName = ""),
            failedStep = SetupResult.Step.COMPLETION,
        )

        assertFalse(
            state.completedStepLabels.contains(OnboardingLabels.SOURCE_DONE),
            "a blank income source name means step 4 had nothing to save",
        )
    }
}
