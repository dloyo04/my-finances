package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The feature's entry point: the container half of the container/presentational
 * split, with [DashboardScreen] as the presentational half — the same shape
 * `feature/onboarding`'s `OnboardingRoute` already uses.
 *
 * Resolving the ViewModel and collecting its state live here and nowhere else,
 * which is why [DashboardScreen] stays a pure function of its arguments and
 * needs neither Koin nor a database to test.
 *
 * [onAddEntry] defaults to a no-op: the "Movimientos" destination this button
 * would open does not exist yet (`androidApp`'s shell still shows its own
 * placeholder there), and a feature module never reaches into another
 * feature's screen directly.
 */
@Composable
fun DashboardRoute(
    onAddEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DashboardScreen(
        state = state,
        onRetry = viewModel::retry,
        onAddEntry = onAddEntry,
        modifier = modifier,
    )
}
