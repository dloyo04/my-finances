package com.myfinances.android.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Which of the app's entry points the composition root should draw.
 *
 * [Loading] is a real state, not a placeholder: whether setup was completed lives
 * in the database, so the answer is not available in the first frame. Defaulting
 * to either screen and correcting a moment later shows a flash of the wrong app.
 *
 * [Failed] exists because the alternative is worse than an error screen. Both of
 * the gate's collaborators read Room; if one throws, a gate without this state
 * stays on [Loading] forever, and the user gets a permanently blank surface with
 * no message and no way out but a reinstall.
 */
sealed interface StartupState {
    data object Loading : StartupState
    data object FirstRun : StartupState
    data object Ready : StartupState
    data object Failed : StartupState
}

/**
 * The first-run gate.
 *
 * Onboarding is a gate BEFORE the shell, not a tab inside it: a user with no
 * account has nothing for the dock's destinations to show, and a wizard reachable
 * from a tab can be skipped and then re-entered halfway.
 *
 * The collaborators arrive as suspending functions rather than as their use-case
 * classes. The gate needs "ask whether setup is done", "apply the saved base
 * currency" and "repair the seeded categories"; depending on the concrete classes
 * would put `:shared:onboarding`'s whole graph — a Room database included — into
 * every test of this decision.
 */
class StartupViewModel(
    private val hasCompletedSetup: suspend () -> Boolean,
    private val hydrateBaseCurrency: suspend () -> Unit,
    private val reconcileSystemCategories: suspend () -> Unit = {},
) : ViewModel() {

    private val _state = MutableStateFlow<StartupState>(StartupState.Loading)
    val state: StateFlow<StartupState> = _state.asStateFlow()

    init {
        resolve()
    }

    /**
     * Called by the wizard when it reports having finished, and by the error
     * screen's retry. Both run the same sequence, deliberately: setup awaits its
     * own completion write before returning, so re-reading the flag here is
     * guaranteed to see it, and one path means the failure handling below cannot
     * drift between the two entries.
     *
     * Hydration running a second time is the point rather than a side effect.
     * `SetupUseCase` writes the chosen base currency to the database and never
     * applies it to the runtime holder every screen reads — this is the only
     * thing that does.
     */
    fun resolve() {
        _state.value = StartupState.Loading
        viewModelScope.launch {
            try {
                hydrateBaseCurrency()
                val completed = hasCompletedSetup()
                if (completed) repairSeededCategories()
                _state.value =
                    if (completed) StartupState.Ready else StartupState.FirstRun
            } catch (cancellation: CancellationException) {
                // Cancellation is not a startup failure — it is this scope being
                // torn down. Swallowing it would report a broken database on
                // every rotation.
                throw cancellation
            } catch (failure: Throwable) {
                _state.value = StartupState.Failed
            }
        }
    }

    /**
     * Repairs the display copy and styling of categories seeded by an older
     * version — only ever for an install that already finished setup, since a
     * first run writes a correct tree moments later anyway.
     *
     * It swallows its own failures ON PURPOSE, unlike the two collaborators
     * around it. Those are load-bearing: without the base currency the app
     * misreads money, and without the setup flag it cannot choose a screen. This
     * one is cosmetic — the app works perfectly with the old names — so letting
     * it reach the outer catch would mean a repair that cannot run keeps the user
     * out of their own data. Wrong names are a far smaller harm than no app.
     */
    private suspend fun repairSeededCategories() {
        try {
            reconcileSystemCategories()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (ignored: Throwable) {
            // Deliberately continues to Ready. See this function's own note.
        }
    }
}
