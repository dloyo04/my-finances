package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feature's entry point for the pushed detail screen: the container half of the container/
 * presentational split, with [TransactionDetailScreen] as the presentational half — the same
 * shape [TransactionsListRoute]/[DashboardRoute] already use.
 *
 * [entryId] is resolved by the caller from `androidApp`'s own `TransactionDetailRoute` navigation
 * argument (design "Navigation contract": `toRoute<TransactionDetailRoute>()`), never read from
 * this composable — this module gains no navigation dependency, per design D4.
 *
 * `koinViewModel { parametersOf(entryId) }` resolves [TransactionDetailViewModel] through
 * [LedgerFeatureModule]'s parameterized `viewModel` binding — confirmed on this classpath via
 * `koin-compose-viewmodel`'s own `koinViewModel(parameters: ParametersDefinition?)` signature, so
 * no fallback API was needed (design's noted open question).
 */
@Composable
fun TransactionDetailRoute(
    entryId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionDetailViewModel = koinViewModel { parametersOf(entryId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TransactionDetailScreen(
        state = state,
        onRetry = viewModel::retry,
        onBack = onBack,
        modifier = modifier,
    )
}
