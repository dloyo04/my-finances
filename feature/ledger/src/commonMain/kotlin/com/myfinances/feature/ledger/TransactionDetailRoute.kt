package com.myfinances.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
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
 * this composable — this module gains no navigation dependency, per design D4. [onEdit] is
 * likewise handed the same [entryId] rather than reading it back off a route object, so this
 * composable stays free of any navigation-library import.
 *
 * `koinViewModel { parametersOf(entryId) }` resolves [TransactionDetailViewModel] through
 * [LedgerFeatureModule]'s parameterized `viewModel` binding — confirmed on this classpath via
 * `koin-compose-viewmodel`'s own `koinViewModel(parameters: ParametersDefinition?)` signature, so
 * no fallback API was needed (design's noted open question).
 *
 * [LifecycleResumeEffect] re-fires [TransactionDetailViewModel.retry] every time this route
 * resumes (design D9) — including the very first composition, since ON_RESUME follows right
 * behind it. That first call is redundant with [TransactionDetailViewModel]'s own `init` load, but
 * `retry()` is one idempotent by-id read, so the extra call is harmless. Without this, popping back
 * from the edit form restores the SAME [TransactionDetailViewModel] instance — which only loads
 * from `init`/`retry()` — and the screen would keep showing the pre-edit values.
 */
@Composable
fun TransactionDetailRoute(
    entryId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: () -> Unit = onBack,
    modifier: Modifier = Modifier,
    viewModel: TransactionDetailViewModel = koinViewModel { parametersOf(entryId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.retry()
        onPauseOrDispose { }
    }

    TransactionDetailScreen(
        state = state,
        onRetry = viewModel::retry,
        onBack = onBack,
        onEdit = { onEdit(entryId) },
        onDelete = { viewModel.onDelete(onDeleted) },
        onToggleDebtSettled = viewModel::onToggleDebtSettled,
        modifier = modifier,
    )
}
