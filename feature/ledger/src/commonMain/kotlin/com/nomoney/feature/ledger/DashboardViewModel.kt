package com.nomoney.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.DashboardHome
import com.nomoney.reporting.domain.SubscriptionCountLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Fetches one [DashboardHome] for a `from..to` period. A function type rather
 * than `GetDashboardHomeUseCase` itself — the same seam shape as onboarding's
 * `RunSetup`: the ViewModel needs "something that answers a date range with a
 * [DashboardHome]", not the use case's five collaborators. `:shared:reporting`
 * already covers the orchestration behind it.
 */
typealias LoadDashboardHome = suspend (LocalDate, LocalDate) -> DashboardHome

/**
 * State holder for the Dashboard home screen.
 *
 * Loads once on construction, for the CURRENT calendar month — the first of
 * the month through [today]'s date — and republishes [DashboardUiState.Empty]
 * or [DashboardUiState.Populated] straight from [DashboardHome.hasNoEntries]
 * instead of re-deriving it (design D-B). [retry] re-runs the same load, for
 * both the [DashboardUiState.Failed] screen's retry action and a future
 * pull-to-refresh.
 *
 * A thrown [CancellationException] is rethrown rather than turned into
 * [DashboardUiState.Failed] — cancellation must propagate, never read as a
 * load failure.
 *
 * No injected [kotlinx.coroutines.CoroutineDispatcher] here — same shape as
 * `OnboardingViewModel`: the load runs directly in [viewModelScope] (whose
 * own context is `Dispatchers.Main.immediate`), and tests control it the same
 * way `OnboardingViewModelTest` does, via `Dispatchers.setMain(testDispatcher)`.
 * A per-instance dispatcher parameter here would be a seam nothing in this
 * module's DI ([com.nomoney.feature.ledger.di.ledgerFeatureModule]) ever
 * fills, which is exactly the "hardcoded default nobody overrides in
 * production" shape `nomoney-coroutines` warns against.
 */
class DashboardViewModel(
    private val loadDashboardHome: LoadDashboardHome,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val loadBalanceForecast: BalanceForecastLoader? = null,
    private val loadSubscriptionCount: SubscriptionCountLoader? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load(showLoading = true)
    }

    /** Silently reloads from the repository so deletions, edits, or widget entries reflect immediately. */
    fun refresh() {
        load(showLoading = false)
    }

    private fun load(showLoading: Boolean = true) {
        if (showLoading) _state.value = DashboardUiState.Loading
        viewModelScope.launch {
            try {
                val to = today()
                val from = LocalDate(to.year, to.monthNumber, 1)
                val home = loadDashboardHome(from, to)
                _state.value = if (home.hasNoEntries) {
                    DashboardUiState.Empty
                } else {
                    val forecast = runCatching {
                        loadBalanceForecast?.invoke(home.summary.reportingCurrency, to)
                    }.getOrNull()
                    val subCount = runCatching {
                        loadSubscriptionCount?.count() ?: 0
                    }.getOrDefault(0)
                    DashboardUiState.Populated(
                        home = home,
                        forecast = forecast,
                        subscriptionSuggestionCount = subCount,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                _state.value = DashboardUiState.Failed
            }
        }
    }
}
