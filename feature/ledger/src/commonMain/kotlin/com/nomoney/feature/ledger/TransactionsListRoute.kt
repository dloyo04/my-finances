package com.nomoney.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The feature's entry point for the "Movimientos" tab: the container half of the container/
 * presentational split, with [TransactionsListScreen] as the presentational half — the same
 * shape [DashboardRoute] already uses.
 *
 * Resolving the ViewModel and collecting its state live here and nowhere else, which is why
 * [TransactionsListScreen] stays a pure function of its arguments and needs neither Koin nor a
 * database to test.
 *
 * [onAddEntry] defaults to a no-op: the "Movimientos" add-entry destination does not exist yet
 * (spec R7), mirroring [DashboardRoute.onAddEntry]'s own inert default.
 *
 * [onEntryClick] defaults to a no-op the same way, and stays a narrow `(String) -> Unit` rather
 * than a `NavHostController` — this module gains no navigation dependency, per design D4; the
 * navigate call itself lives in `androidApp`'s shell.
 *
 * [onBack] defaults to `null`, same as [TransactionsListScreen.onBack] — the shell passes a real
 * callback only when this route is pushed rather than shown as the Movimientos tab.
 */
@Composable
fun TransactionsListRoute(
    onAddEntry: () -> Unit = {},
    onEntryClick: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: TransactionsListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    TransactionsListScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onDebtFilterChange = viewModel::onDebtFilterChange,
        onTagSelected = viewModel::onTagSelected,
        onAccountIdToggled = viewModel::onAccountIdToggled,
        onClearAccounts = viewModel::clearAccountFilter,
        onClearFilters = viewModel::clearAllFilters,
        onRetry = viewModel::retry,
        onAddEntry = onAddEntry,
        onEntryClick = onEntryClick,
        onBack = onBack,
        modifier = modifier,
    )
}
