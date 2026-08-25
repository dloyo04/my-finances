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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
    private val reconcileFailure: Throwable? = null,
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

    suspend fun reconcileSystemCategories() {
        calls += RECONCILE
        reconcileFailure?.let { throw it }
    }

    companion object {
        const val HYDRATE = "hydrate"
        const val QUERY = "query"
        const val RECONCILE = "reconcile"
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
        reconcileSystemCategories = probe::reconcileSystemCategories,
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

        // The WHOLE list, not just the pair: the repair was added after this test
        // and appending it silently is exactly what an exact assertion is for.
        // It runs last on purpose — it is the only step that is not load-bearing.
        assertEquals(
            listOf(StartupProbe.HYDRATE, StartupProbe.QUERY, StartupProbe.RECONCILE),
            probe.calls,
        )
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

    /**
     * The repair runs for an install that already finished setup — that is the
     * only kind that can be carrying categories an older version seeded.
     */
    @Test
    fun `an existing install repairs its seeded categories on the way in`() = runTest(dispatcher) {
        val probe = StartupProbe(setupComplete = true)
        val viewModel = viewModel(probe)

        advanceUntilIdle()

        assertEquals(StartupState.Ready, viewModel.state.value)
        assertTrue(StartupProbe.RECONCILE in probe.calls)
    }

    /**
     * A first run must NOT repair: setup writes a correct tree moments later, so
     * running it here reads the database for nothing before the wizard has even
     * created anything to read.
     */
    @Test
    fun `a fresh install does not repair a tree it has not seeded yet`() = runTest(dispatcher) {
        val probe = StartupProbe(setupComplete = false)
        val viewModel = viewModel(probe)

        advanceUntilIdle()

        assertEquals(StartupState.FirstRun, viewModel.state.value)
        assertFalse(StartupProbe.RECONCILE in probe.calls)
    }

    /**
     * The whole point of isolating the repair. It is cosmetic — the app works
     * with the old names — so a repair that cannot run must never be able to keep
     * the user out of their own data. Asserted on Ready rather than on "no
     * exception": the outer catch would swallow it too, and turn it into Failed.
     */
    @Test
    fun `a repair that fails still lets the user in`() = runTest(dispatcher) {
        val probe = StartupProbe(
            setupComplete = true,
            reconcileFailure = IllegalStateException("category write rejected"),
        )
        val viewModel = viewModel(probe)

        advanceUntilIdle()

        assertEquals(StartupState.Ready, viewModel.state.value)
    }
}
