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
    // on it. Standard, not Unconfined: Unconfined runs eagerly to the first
    // suspension, so assertions would read completed state whether or not the
    // scheduler was ever advanced, making every `advanceUntilIdle()` load-bearing.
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

    /**
     * Walks a fresh ViewModel to the Source step, as every `finishSetup` test
     * needs — through both hand-off cards, matching the real navigation order.
     */
    private fun OnboardingViewModel.walkToSource(form: OnboardingForm = validForm) {
        onFormChange(form)
        goToCurrency()
        goToAccountIntro()
        goToAccount()
        goToSourceIntro()
        goToSource()
    }

    @Test
    fun `starts on Welcome with an empty form and nothing submitted`() {
        val state = viewModel().state.value

        assertEquals(OnboardingStep.Welcome, state.step)
        assertEquals(OnboardingForm(), state.form, "the name promises an empty form")
        assertFalse(state.isSubmitting)
        assertEquals(null, state.failedStep)
    }

    @Test
    fun `goToCurrency always advances since Welcome collects nothing to guard`() {
        val vm = viewModel()

        vm.goToCurrency()

        assertEquals(OnboardingStep.Currency, vm.state.value.step)
    }

    @Test
    fun `goToAccountIntro is refused without a chosen currency`() {
        val vm = viewModel()
        vm.goToCurrency()

        vm.goToAccountIntro()

        assertEquals(OnboardingStep.Currency, vm.state.value.step, "an unset currency must not be walkable past")
    }

    @Test
    fun `goToAccountIntro advances once a currency is chosen`() {
        val vm = viewModel()
        vm.onFormChange(OnboardingForm(baseCurrency = CurrencyCode("USD")))
        vm.goToCurrency()

        vm.goToAccountIntro()

        assertEquals(OnboardingStep.AccountIntro, vm.state.value.step)
    }

    @Test
    fun `goToAccount advances unconditionally from the hand-off card`() {
        val vm = viewModel()
        vm.onFormChange(OnboardingForm(baseCurrency = CurrencyCode("USD")))
        vm.goToCurrency()
        vm.goToAccountIntro()

        vm.goToAccount()

        assertEquals(OnboardingStep.Account, vm.state.value.step)
    }

    @Test
    fun `goToAccount seeds the account currency from the base currency as a starting guess`() {
        val vm = viewModel()
        vm.onFormChange(OnboardingForm(baseCurrency = CurrencyCode("EUR")))
        vm.goToCurrency()
        vm.goToAccountIntro()

        vm.goToAccount()

        assertEquals(CurrencyCode("EUR"), vm.state.value.form.accountCurrency)
    }

    @Test
    fun `an account in a different currency than the base currency reaches the domain as such`() = runTest(dispatcher) {
        // The whole point of keeping the two fields separate: an account's own
        // currency is not re-derived from the base currency after `goToAccount`
        // seeds it, and a form that changes one must not silently change the other.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm.copy(baseCurrency = CurrencyCode("USD")))
        vm.goToCurrency()
        vm.goToAccountIntro()
        vm.goToAccount()
        vm.onFormChange(vm.state.value.form.copy(accountCurrency = CurrencyCode("VES")))
        vm.goToSourceIntro()
        vm.goToSource()

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(1, setup.calls)
        assertEquals(CurrencyCode("VES"), setup.lastInput?.account?.currency, "the account keeps its own currency")
        assertEquals(CurrencyCode("USD"), setup.lastInput?.baseCurrency, "net worth still reports in the base currency")
    }

    @Test
    fun `goToSourceIntro is refused while the account fields are incomplete`() {
        val vm = viewModel()
        vm.onFormChange(OnboardingForm(baseCurrency = CurrencyCode("USD")))
        vm.goToCurrency()
        vm.goToAccountIntro()
        vm.goToAccount()

        vm.goToSourceIntro()

        assertEquals(OnboardingStep.Account, vm.state.value.step, "an incomplete account must not be walkable past")
    }

    @Test
    fun `goToSourceIntro advances once the account fields are valid`() {
        val vm = viewModel()
        vm.onFormChange(validForm)
        vm.goToCurrency()
        vm.goToAccountIntro()
        vm.goToAccount()

        vm.goToSourceIntro()

        assertEquals(OnboardingStep.SourceIntro, vm.state.value.step)
    }

    @Test
    fun `goToSource advances unconditionally from the hand-off card`() {
        val vm = viewModel()
        vm.onFormChange(validForm)
        vm.goToCurrency()
        vm.goToAccountIntro()
        vm.goToAccount()
        vm.goToSourceIntro()

        vm.goToSource()

        assertEquals(OnboardingStep.Source, vm.state.value.step)
    }

    @Test
    fun `goBack steps back one screen at a time through the five linear steps`() {
        val vm = viewModel()
        vm.walkToSource()

        vm.goBack()
        assertEquals(OnboardingStep.SourceIntro, vm.state.value.step)

        vm.goBack()
        assertEquals(OnboardingStep.Account, vm.state.value.step)

        vm.goBack()
        assertEquals(OnboardingStep.AccountIntro, vm.state.value.step)

        vm.goBack()
        assertEquals(OnboardingStep.Currency, vm.state.value.step)

        vm.goBack()
        assertEquals(OnboardingStep.Welcome, vm.state.value.step)
    }

    @Test
    fun `goBack from Welcome is a no-op since there is nothing before it`() {
        val vm = viewModel()

        vm.goBack()

        assertEquals(OnboardingStep.Welcome, vm.state.value.step)
    }

    @Test
    fun `goBack keeps every typed field exactly as it was`() {
        // Stepping back must not read as "start over": the reference design's own
        // Account/Source hand-off cards never re-ask anything already typed.
        val vm = viewModel()
        vm.walkToSource()

        vm.goBack()

        assertEquals(validForm.accountName, vm.state.value.form.accountName)
        assertEquals(validForm.openingBalance, vm.state.value.form.openingBalance)
        assertEquals(validForm.baseCurrency, vm.state.value.form.baseCurrency)
    }

    @Test
    fun `canGoBack is true only on the five linear data-entry steps`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canGoBack, "Welcome has nothing before it")

        vm.goToCurrency()
        assertTrue(vm.state.value.canGoBack)

        vm.onFormChange(OnboardingForm(baseCurrency = CurrencyCode("USD")))
        vm.goToAccountIntro()
        assertTrue(vm.state.value.canGoBack)

        vm.goToAccount()
        assertTrue(vm.state.value.canGoBack)

        vm.onFormChange(validForm)
        vm.goToSourceIntro()
        assertTrue(vm.state.value.canGoBack)

        vm.goToSource()
        assertTrue(vm.state.value.canGoBack)
    }

    @Test
    fun `finishSetup runs once and lands on Completed`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource()

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(1, setup.calls)
        assertEquals(OnboardingStep.Completed, vm.state.value.step)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `finishSetup called from Welcome does not reach the domain`() = runTest(dispatcher) {
        // The guard this pins: `formIsValid` requires `step` to be Source or Error.
        // Dropping that clause (as a rewrite of the old single-screen `canSubmit`
        // once did, before it checked `step` at all) would let ANY caller run
        // setup from wherever the wizard happens to be sitting.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm)

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(0, setup.calls, "setup must only run from Source or Error")
        assertEquals(OnboardingStep.Welcome, vm.state.value.step)
    }

    @Test
    fun `finishSetup with an incomplete form does not reach the domain`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        // Reaches Source honestly, then breaks the account name from underneath —
        // `goToSource`'s own guard cannot be bypassed this way, but `finishSetup`'s
        // guard must still catch a form that regressed after the walk.
        vm.walkToSource()
        vm.onFormChange(vm.state.value.form.copy(accountName = ""))

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(0, setup.calls, "an invalid form must never reach the use case")
    }

    @Test
    fun `a signed zero balance reaches the domain instead of going dead at Source`() = runTest(dispatcher) {
        // `accountStepValid` accepts "-0" as zero, not negative — pinned by
        // `OnboardingUiStateTest`. `toSetupInput` used to disagree with a bare
        // `startsWith("-")`, so a "-0" balance walked past the Account step
        // cleanly and then made `finishSetup` silently return null: the Create
        // and Skip buttons would go dead with nothing on screen explaining why.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource(validForm.copy(openingBalance = "-0"))

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(1, setup.calls, "a signed zero must reach the use case like any other zero balance")
    }

    @Test
    fun `skipSource clears the income source name and still runs setup`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource(validForm.copy(incomeSourceName = "algo a medio escribir"))

        vm.skipSource()
        advanceUntilIdle()

        assertEquals(1, setup.calls)
        assertEquals(null, setup.lastInput?.incomeSource, "a skip must not create a source from a stray draft")
        assertEquals("", vm.state.value.form.incomeSourceName)
    }

    @Test
    fun `skipSource works directly from the hand-off card without ever visiting the real form`() = runTest(dispatcher) {
        // The whole reason `formIsValid` now accepts SourceIntro too: the reference
        // design's own "Saltar por ahora" lives on that hand-off card, not the real
        // `FuenteIngresoEdit`-shaped form the user never has to open to skip it.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.onFormChange(validForm)
        vm.goToCurrency()
        vm.goToAccountIntro()
        vm.goToAccount()
        vm.goToSourceIntro()

        vm.skipSource()
        advanceUntilIdle()

        assertEquals(1, setup.calls)
        assertEquals(OnboardingStep.Completed, vm.state.value.step)
    }

    @Test
    fun `a named income source is carried through`() = runTest(dispatcher) {
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource(validForm.copy(incomeSourceName = "Sueldo"))

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals("Sueldo", setup.lastInput?.incomeSource?.name)
    }

    @Test
    fun `a failed step moves the wizard to Error instead of being swallowed`() = runTest(dispatcher) {
        // `SetupResult.FailedAt` names the step on purpose. Collapsing it into a
        // generic error would throw away the only thing that tells the user
        // what to retry — and the Error step's own title is built from it.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.ACCOUNT))
        val vm = viewModel(setup)
        vm.walkToSource()

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(SetupResult.Step.ACCOUNT, vm.state.value.failedStep)
        assertEquals(OnboardingStep.Error, vm.state.value.step)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `retrying from Error reuses the same account id so setup can resume`() = runTest(dispatcher) {
        // This test asserted the OPPOSITE once, and the inversion was a
        // data-corruption bug: a FRESH id per attempt defeats `SetupUseCase`'s own
        // `getById(id) == null` guard, so a retry after a partial failure inserts
        // a SECOND account into a ledger whose whole job is to be right about money.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY))
        // A counting generator, so "same id" is proven against a source that COULD
        // have produced a different one. Against a constant the assertion would
        // hold no matter what the ViewModel did.
        var idsGenerated = 0
        val vm = viewModel(setup, newId = { "acc-${++idsGenerated}" })
        vm.walkToSource()

        vm.finishSetup()
        advanceUntilIdle()
        val first = setup.lastInput?.account?.id

        vm.finishSetup() // the Error step's own retry action
        advanceUntilIdle()
        val second = setup.lastInput?.account?.id

        assertIs<String>(first)
        assertIs<String>(second)
        assertEquals(first, second, "a retry must resume the same account, not create a second one")
        assertEquals(1, idsGenerated, "the id is minted once per wizard, not once per attempt")
    }

    @Test
    fun `retrying from Error keeps the failedStep and step visible while the retry is in flight`() = runTest(dispatcher) {
        // `finishSetup` clears `failedStep` only on the SUCCESS branch now, not
        // pre-emptively before launching — a retry from Error stays `step == Error`
        // for the whole in-flight window, so clearing `failedStep` early would leave
        // that screen holding a null cause for a step it is still, visibly, on.
        val setup = FakeSetup(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY))
        val vm = viewModel(setup)
        vm.walkToSource()
        vm.finishSetup()
        advanceUntilIdle()

        vm.finishSetup()
        // Deliberately NOT advanced past this point: this is the in-flight window.

        assertEquals(OnboardingStep.Error, vm.state.value.step)
        assertEquals(SetupResult.Step.BASE_CURRENCY, vm.state.value.failedStep)
        assertTrue(vm.state.value.isSubmitting)

        advanceUntilIdle()
    }

    @Test
    fun `a completed wizard cannot be submitted again`() = runTest(dispatcher) {
        // `formIsValid` requires `step` to be Source or Error; Completed is neither.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource()
        vm.finishSetup()
        advanceUntilIdle()

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(1, setup.calls, "setup must not run twice for one wizard")
    }

    @Test
    fun `the account opens on the injected date rather than whenever the test runs`() = runTest(dispatcher) {
        // The seam existed and nothing used it once: every test ran on the real
        // system clock, and `openingDate` — a real ledger value — appeared in no
        // assertion anywhere. Deleting the parameter and inlining the clock left
        // the suite green, which is the definition of an unexercised seam.
        val setup = FakeSetup(SetupResult.Success)
        val vm = viewModel(setup)
        vm.walkToSource()

        vm.finishSetup()
        advanceUntilIdle()

        assertEquals(fixedToday, setup.lastInput?.account?.openingDate)
    }
}
