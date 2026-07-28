package com.myfinances.feature.onboarding

import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * A fake standing in for `SetupUseCase`, which is a concrete class with six
 * collaborators. The seam is [OnboardingViewModel]'s own `RunSetup` function
 * type: the ViewModel needs "something that takes a SetupInput and returns a
 * SetupResult", not the orchestration behind it — which `:shared:onboarding`
 * already tests on its own.
 */
private class FakeSetup(private val result: SetupResult) {
    var calls = 0
        private set
    var lastInput: SetupInput? = null
        private set

    suspend operator fun invoke(input: SetupInput): SetupResult {
        calls++
        lastInput = input
        return result
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        setup: FakeSetup = FakeSetup(SetupResult.Success),
    ) = OnboardingViewModel(runSetup = { setup(it) })

    private val validForm = OnboardingForm(
        accountName = "Cuenta corriente",
        openingBalance = "1000",
        baseCurrency = CurrencyCode("USD"),
        incomeSourceName = "",
    )

    @Test
    fun `starts on the first step with an empty form and nothing submitted`() {
        val state = viewModel().state.value

        assertEquals(OnboardingStep.Account, state.step)
        assertFalse(state.isSubmitting)
        assertEquals(null, state.failedStep)
    }

    @Test
    fun `a blank account name blocks submission`() {
        val vm = viewModel()

        vm.onFormChange(validForm.copy(accountName = "   "))

        assertFalse(vm.state.value.canSubmit, "a nameless account must not be submittable")
    }

    @Test
    fun `a non-numeric opening balance blocks submission`() {
        // The balance becomes `Money`, which is BigDecimal-backed. Letting a
        // bad string through would surface as an exception from the domain
        // rather than as a field the user can fix.
        val vm = viewModel()

        vm.onFormChange(validForm.copy(openingBalance = "mil pesos"))

        assertFalse(vm.state.value.canSubmit)
    }

    @Test
    fun `a complete form is submittable`() {
        val vm = viewModel()

        vm.onFormChange(validForm)

        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `submitting runs setup once and lands on completed`() = runTest {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.submit()
        advanceUntilIdle()

        assertEquals(1, setup.calls)
        assertEquals(OnboardingStep.Completed, vm.state.value.step)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `submitting an incomplete form does not reach the domain`() = runTest {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(accountName = ""))

        vm.submit()
        advanceUntilIdle()

        assertEquals(0, setup.calls, "an invalid form must never reach the use case")
        assertEquals(OnboardingStep.Account, vm.state.value.step)
    }

    @Test
    fun `a blank income source is sent as absent rather than as an empty name`() {
        // `SetupInput.incomeSource` is nullable precisely because it is
        // optional. Passing a blank-named source would create a real one the
        // user never asked for.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(incomeSourceName = "   "))

        vm.submit()

        assertEquals(null, setup.lastInput?.incomeSource)
    }

    @Test
    fun `a named income source is carried through`() {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(incomeSourceName = "Sueldo"))

        vm.submit()

        assertEquals("Sueldo", setup.lastInput?.incomeSource?.name)
    }

    @Test
    fun `a failed step is surfaced instead of being swallowed`() {
        // `SetupResult.FailedAt` names the step on purpose. Collapsing it into a
        // generic error would throw away the only thing that tells the user
        // what to retry.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.ACCOUNT))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.submit()

        assertEquals(SetupResult.Step.ACCOUNT, vm.state.value.failedStep)
        assertEquals(OnboardingStep.Account, vm.state.value.step, "a failure must not advance the wizard")
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `retrying after a failure clears the previous failure`() {
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)
        vm.submit()

        vm.onFormChange(validForm.copy(accountName = "Otra cuenta"))

        assertEquals(null, vm.state.value.failedStep, "editing the form must clear a stale failure")
    }

    @Test
    fun `the account id is generated per submission rather than reused`() {
        // Two submissions must not collide on a primary key if the first one
        // partially succeeded.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.ACCOUNT))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.submit()
        val first = setup.lastInput?.account?.id
        vm.onFormChange(validForm)
        vm.submit()
        val second = setup.lastInput?.account?.id

        assertIs<String>(first)
        assertIs<String>(second)
        assertTrue(first != second, "each attempt needs its own account id, got $first twice")
    }
}
