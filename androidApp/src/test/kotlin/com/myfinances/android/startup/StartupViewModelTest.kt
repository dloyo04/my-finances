package com.myfinances.android.startup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Records what startup asked for and in which order, and can be told to fail.
 *
 * Order is the point, not a detail: hydrating the base currency AFTER the app has
 * been let through means the first screen renders every amount against the
 * default currency and then swaps it, which reads as a bug to the user.
 */
private class StartupProbe(
    private val setupComplete: Boolean = true,
    private val hydrationFailures: Int = 0,
    private val queryFailure: Throwable? = null,
) {
    val calls = mutableListOf<String>()
    private var hydrationsAttempted = 0

    suspend fun hydrateBaseCurrency() {
        calls += HYDRATE
        hydrationsAttempted++
        if (hydrationsAttempted <= hydrationFailures) error("database unavailable")
    }

    suspend fun hasCompletedSetup(): Boolean {
        calls += QUERY
        queryFailure?.let { throw it }
        return setupComplete
    }

    companion object {
        const val HYDRATE = "hydrate"
        const val QUERY = "query"
    }
}

/**
 * The first-run gate. This is the one decision made before anything is drawn, so
 * every branch of it is worth a test: getting it wrong either hides the app
 * behind a wizard the user already completed, drops a brand-new install into an
 * empty shell with no account to show, or — the failure path — strands them on a
 * blank screen with no way out.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StartupViewModelTest {

    // Standard, not Unconfined: a gate that resolved synchronously would make the
    // "still loading" test unfalsifiable, because there would be no instant at
    // which the answer is not yet known.
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(probe: StartupProbe) = StartupViewModel(
        hasCompletedSetup = probe::hasCompletedSetup,
        hydrateBaseCurrency = probe::hydrateBaseCurrency,
    )

    @Test
    fun `waits rather than guessing which screen to show`() = runTest(dispatcher) {
        // Whether setup is complete lives in the database, so it is not knowable
        // in the first frame. Defaulting to either screen and correcting later
        // shows the user a flash of the wrong app.
        val vm = viewModel(StartupProbe(setupComplete = true))

        assertEquals(StartupState.Loading, vm.state.value)
    }

    @Test
    fun `an install that already finished setup goes straight to the shell`() = runTest(dispatcher) {
        val vm = viewModel(StartupProbe(setupComplete = true))

        advanceUntilIdle()

        assertEquals(StartupState.Ready, vm.state.value)
    }

    @Test
    fun `a fresh install opens the first-run flow`() = runTest(dispatcher) {
        val vm = viewModel(StartupProbe(setupComplete = false))

        advanceUntilIdle()

        assertEquals(StartupState.FirstRun, vm.state.value)
    }

    @Test
    fun `the base currency is hydrated before the app is let through`() = runTest(dispatcher) {
        // `SetupUseCase` PERSISTS the chosen base currency but never applies it to
        // the runtime `BaseCurrencyConfig`. Hydration is the only thing that
        // closes that gap, so it has to happen before any screen reads it.
        val probe = StartupProbe(setupComplete = true)
        viewModel(probe)

        advanceUntilIdle()

        assertEquals(listOf(StartupProbe.HYDRATE, StartupProbe.QUERY), probe.calls)
    }

    @Test
    fun `finishing setup hydrates the base currency again`() = runTest(dispatcher) {
        // The currency the user just chose was written to the database during
        // setup, not into the runtime holder. Without a second hydration the
        // shell opens on the default currency until the next cold start.
        val probe = StartupProbe(setupComplete = false)
        val vm = viewModel(probe)
        advanceUntilIdle()

        vm.resolve()
        advanceUntilIdle()

        assertEquals(2, probe.calls.count { it == StartupProbe.HYDRATE })
    }

    @Test
    fun `a database failure surfaces instead of hanging on a blank screen`() = runTest(dispatcher) {
        // The trap this guards: with no failure branch the coroutine dies, the
        // state stays Loading forever, and the composition root renders that as
        // an empty surface — no message, no retry, no way out but a reinstall.
        val vm = viewModel(StartupProbe(hydrationFailures = 1))

        advanceUntilIdle()

        assertEquals(StartupState.Failed, vm.state.value)
    }

    @Test
    fun `a failure while reading the setup flag also surfaces`() = runTest(dispatcher) {
        // Both collaborators hit Room, so both need the guard. Covering only the
        // first one would leave the second failing exactly the way this state
        // exists to prevent.
        val vm = viewModel(StartupProbe(queryFailure = IllegalStateException("corrupt row")))

        advanceUntilIdle()

        assertEquals(StartupState.Failed, vm.state.value)
    }

    @Test
    fun `retrying after a failure recovers`() = runTest(dispatcher) {
        // A `Failed` state with no way forward is the blank screen again, just
        // with words on it. Only the FIRST hydration fails here, so a retry that
        // really re-runs the sequence lands on the shell.
        val probe = StartupProbe(setupComplete = true, hydrationFailures = 1)
        val vm = viewModel(probe)
        advanceUntilIdle()

        vm.resolve()
        advanceUntilIdle()

        assertEquals(StartupState.Ready, vm.state.value)
    }

    @Test
    fun `retrying returns to loading rather than leaving the error on screen`() = runTest(dispatcher) {
        val probe = StartupProbe(setupComplete = true, hydrationFailures = 1)
        val vm = viewModel(probe)
        advanceUntilIdle()

        vm.resolve()

        // Not yet advanced: the retry must clear the error the instant it is
        // asked for, or the button looks dead until the database answers.
        assertEquals(StartupState.Loading, vm.state.value)
    }

    @Test
    fun `cancellation is not reported as a startup failure`() = runTest(dispatcher) {
        // `catch (Throwable)` swallowing `CancellationException` would show a
        // broken-database screen every time the scope is torn down. The probe
        // throws it directly, so the gate must let it through untouched.
        val probe = StartupProbe(queryFailure = CancellationException("scope closed"))
        val vm = viewModel(probe)

        advanceUntilIdle()

        assertEquals(
            StartupState.Loading,
            vm.state.value,
            "a cancelled scope must not be shown to the user as a broken database",
        )
    }
}
