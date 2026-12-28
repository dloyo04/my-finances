package com.nomoney.feature.ledger

import com.nomoney.reporting.domain.BalanceForecast
import com.nomoney.reporting.domain.DashboardHome

/**
 * Screen state for the Dashboard home.
 *
 * [Populated] carries the WHOLE [DashboardHome] result — hero, accounts, donut
 * and recent movements all read from that one query result, so no section can
 * ever render a snapshot that disagrees with another (`ledger-dashboard` spec,
 * "Populated state sources from one query"; design D-E).
 *
 * [Empty] and [Populated] are chosen straight from [DashboardHome.hasNoEntries]
 * by [DashboardViewModel] — the screen never re-derives which one applies, same
 * "the empty state is a domain flag" reasoning as design decision D-B.
 *
 * [Failed] carries nothing: the retry action is [DashboardViewModel.retry],
 * wired at the call site — the same shape `StartupState.Failed`/`StartupFailure`
 * already use in `androidApp`. Rendering [Empty] for a read failure would tell a
 * user who has data that it is gone, which is why [Failed] exists as its own
 * case rather than collapsing into [Empty] (design D-E).
 */
sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data object Empty : DashboardUiState
    data class Populated(
        val home: DashboardHome,
        val forecast: BalanceForecast? = null,
        val subscriptionSuggestionCount: Int = 0,
    ) : DashboardUiState
    data object Failed : DashboardUiState
}
