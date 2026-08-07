package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
 */
@Composable
fun TransactionsListRoute(
    onAddEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TransactionsListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TransactionsListScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onRetry = viewModel::retry,
        onAddEntry = onAddEntry,
        modifier = modifier,
    )
}
