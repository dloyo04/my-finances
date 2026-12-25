package com.nomoney.feature.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import org.koin.compose.viewmodel.koinViewModel

/**
 * The container half: resolves the ViewModel and hands its state to
 * [SourcesScreen]. Same container/presentational split every other feature
 * module in this repo uses.
 *
 * [onAddClick] and [onEditSource] are hoisted to the caller rather than handled
 * here, because only the shell knows how to push a form — same reasoning
 * `CategoriesRoute`'s own KDoc gives for its own hoisted callbacks. Both default
 * to a no-op so the tree stays composable and testable without a navigation host.
 */
@Composable
fun SourcesRoute(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit = {},
    onEditSource: (String) -> Unit = {},
    viewModel: SourcesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current

    SourcesScreen(
        state = state,
        onTabSelect = viewModel::onTabSelect,
        onRowClick = onEditSource,
        onArchiveClick = viewModel::onArchiveClick,
        onAddClick = onAddClick,
        onDismissDialog = viewModel::onDismissDialog,
        onConfirmArchive = { sourceId ->
            viewModel.onConfirmArchive(sourceId)
            feedback.delete("Fuente archivada")
        },
        modifier = modifier,
    )
}
