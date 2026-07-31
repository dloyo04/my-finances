package com.myfinances.feature.onboarding

import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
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

    // ONE scheduler, shared with `runTest(dispatcher)` below. Built bare, this
    // dispatcher carried its own, and `runTest { }` built a second — so every
    // `advanceUntilIdle()` in this file advanced a scheduler with nothing queued
    // on it. The tests passed only because Unconfined runs eagerly and the fake
    // never suspends; the day `RunSetup` gains a real suspension point they would
    // have started reading pre-completion state.
    //
    // STANDARD, not Unconfined, for the second half of that: Unconfined runs eagerly
    // to the first suspension, so the assertions read completed state whether or not
    // the scheduler was ever advanced. Standard makes every `advanceUntilIdle()` in
    // this file load-bearing — the same choice `StartupViewModelTest` makes.
    private val scheduler = kotlinx.coroutines.test.TestCoroutineScheduler()
    private val dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        setup: FakeSetup = FakeSetup(SetupResult.Success),
        today: () -> LocalDate = { fixedToday },
        newId: () -> String = { "acc-fixed" },
    ) = OnboardingViewModel(runSetup = { setup(it) }, newId = newId, today = today)

    private val fixedToday = LocalDate(2026, 1, 15)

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
        assertEquals(OnboardingForm(), state.form, "the name promises an empty form")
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
    fun `submitting runs setup once and lands on completed`() = runTest(dispatcher) {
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
    fun `submitting an incomplete form does not reach the domain`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(accountName = ""))

        vm.submit()
        advanceUntilIdle()

        assertEquals(0, setup.calls, "an invalid form must never reach the use case")
        assertEquals(OnboardingStep.Account, vm.state.value.step)
    }

    @Test
    fun `a blank income source is sent as absent rather than as an empty name`() = runTest(dispatcher) {
        // `SetupInput.incomeSource` is nullable precisely because it is
        // optional. Passing a blank-named source would create a real one the
        // user never asked for.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(incomeSourceName = "   "))

        vm.submit()
        advanceUntilIdle()

        // The call count comes FIRST. `lastInput` starts null, so asserting
        // `null?.incomeSource == null` alone would pass for a submission that never
        // happened — proving absence against nothing.
        assertEquals(1, setup.calls)
        assertEquals(null, setup.lastInput?.incomeSource)
    }

    @Test
    fun `a named income source is carried through`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(incomeSourceName = "Sueldo"))

        vm.submit()
        advanceUntilIdle()

        assertEquals("Sueldo", setup.lastInput?.incomeSource?.name)
    }

    @Test
    fun `a failed step is surfaced instead of being swallowed`() = runTest(dispatcher) {
        // `SetupResult.FailedAt` names the step on purpose. Collapsing it into a
        // generic error would throw away the only thing that tells the user
        // what to retry.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.ACCOUNT))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.submit()
        advanceUntilIdle()

        assertEquals(SetupResult.Step.ACCOUNT, vm.state.value.failedStep)
        assertEquals(OnboardingStep.Account, vm.state.value.step, "a failure must not advance the wizard")
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `retrying after a failure clears the previous failure`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)
        vm.submit()
        advanceUntilIdle()

        vm.onFormChange(validForm.copy(accountName = "Otra cuenta"))

        assertEquals(null, vm.state.value.failedStep, "editing the form must clear a stale failure")
    }

    @Test
    fun `retrying reuses the same account id so setup can resume`() = runTest(dispatcher) {
        // This test asserted the OPPOSITE, and the inversion was a data-corruption
        // bug: "two submissions must not collide on a primary key if the first one
        // partially succeeded". They cannot collide — `SetupUseCase` guards the
        // account step with `getById(id) == null`, and that guard is what handles
        // the collision. A FRESH id per attempt is precisely what defeats it: the
        // guard can never see the account the previous attempt already created, so
        // a retry after a partial failure inserts a SECOND account with the same
        // name and opening balance, into a ledger whose whole job is to be right
        // about money.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY))
        // A counting generator, so "same id" is proven against a source that COULD
        // have produced a different one. Against a constant the assertion would hold
        // no matter what the ViewModel did.
        var idsGenerated = 0
        val vm = viewModel(setup, newId = { "acc-${++idsGenerated}" })
        vm.onFormChange(validForm)

        vm.submit()
        advanceUntilIdle()
        val first = setup.lastInput?.account?.id
        vm.onFormChange(validForm)
        vm.submit()
        advanceUntilIdle()
        val second = setup.lastInput?.account?.id

        assertIs<String>(first)
        assertIs<String>(second)
        assertEquals(
            first,
            second,
            "a retry must resume the same account, not create a second one",
        )
        assertEquals(1, idsGenerated, "the id is minted once per wizard, not once per attempt")
    }

    @Test
    fun `an edit made after a failure travels with the retry`() = runTest(dispatcher) {
        // The other half of the fix, and the reason the id alone is not enough.
        // A stable id makes `SetupUseCase`'s guard see the account a previous
        // attempt created — so if that step then SKIPPED, the user's correction
        // would be silently dropped and they would be looking at a screen that
        // says "Todo listo" over the name they just fixed.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY))
        val vm = viewModel(setup)
        vm.onFormChange(validForm)
        vm.submit()
        advanceUntilIdle()

        vm.onFormChange(validForm.copy(accountName = "Nombre corregido"))
        vm.submit()
        advanceUntilIdle()

        assertEquals("Nombre corregido", setup.lastInput?.account?.name)
    }

    @Test
    fun `the income source id stays tied to the account across a retry`() = runTest(dispatcher) {
        // It is derived from the account id, so it inherits the same guarantee —
        // and the same defect if the account id drifts. `SetupUseCase` guards the
        // income-source step the same way.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE))
        // Counting, not constant — the rule the account-id sibling above states and
        // this test was breaking. Against `{ "acc-fixed" }` both reads are equal no
        // matter what the ViewModel does, so it stayed green against the very defect
        // it names.
        var idsGenerated = 0
        val vm = viewModel(setup, newId = { "acc-${++idsGenerated}" })
        vm.onFormChange(validForm.copy(incomeSourceName = "Sueldo"))

        vm.submit()
        advanceUntilIdle()
        val first = setup.lastInput?.incomeSource?.id
        vm.onFormChange(validForm.copy(incomeSourceName = "Sueldo"))
        vm.submit()
        advanceUntilIdle()
        val second = setup.lastInput?.incomeSource?.id

        // Both reads asserted non-null before comparing, exactly as the account-id
        // sibling above does. Without it two nulls compare equal and the id-stability
        // property this test names is pinned by nothing.
        assertIs<String>(first)
        assertIs<String>(second)
        assertEquals(first, second)
    }

    @Test
    fun `a negative opening balance blocks submission`() {
        // `Account.init{}` rejects it too, but that arrives as FailedAt(ACCOUNT) —
        // the channel built for repository errors — so a mistyped minus sign would
        // read as "we could not create the account" rather than as a field to fix.
        val vm = viewModel()

        vm.onFormChange(validForm.copy(openingBalance = "-5"))

        assertFalse(vm.state.value.canSubmit)
    }

    @Test
    fun `no chosen currency blocks submission`() {
        // The one `canSubmit` clause nothing pinned: `validForm` always carries USD,
        // so deleting `baseCurrency != null` left the whole suite green.
        val vm = viewModel()

        vm.onFormChange(validForm.copy(baseCurrency = null))

        assertFalse(vm.state.value.canSubmit)
    }

    @Test
    fun `the account opens on the injected date rather than whenever the test runs`() = runTest(dispatcher) {
        // The seam existed and nothing used it: every test ran on the real system
        // clock, and `openingDate` — a real ledger value — appeared in no assertion
        // anywhere. Deleting the parameter and inlining the clock left the suite
        // green, which is the definition of an unexercised seam.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.submit()
        advanceUntilIdle()

        assertEquals(fixedToday, setup.lastInput?.account?.openingDate)
    }

    @Test
    fun `a completed wizard cannot be submitted again`() = runTest(dispatcher) {
        // `canSubmit` never looked at `step`, so the completed state left it true.
        // No screen reaches it today, but `submit()`'s own guard is justified on the
        // grounds that the button is only ONE caller — and that reasoning is exactly
        // what stops holding here.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm)
        vm.submit()
        advanceUntilIdle()

        vm.submit()
        advanceUntilIdle()

        assertEquals(1, setup.calls, "setup must not run twice for one wizard")
    }
}
