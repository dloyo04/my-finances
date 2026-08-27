package com.myfinances.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The container half: resolves the ViewModel and hands its state to
 * [CategoriesScreen]. Same container/presentational split every other feature
 * module in this repo uses.
 *
 * [onEditCategory] and [onCreateCategory] are hoisted to the caller rather than
 * handled here, because only the shell knows how to push a destination. They
 * are supplied with no-op defaults for exactly as long as the edit screen does
 * not exist: the alternative is a route that cannot be composed at all until an
 * unrelated slice lands, which would make the tree untestable on a device for
 * no reason. The sheet still closes on either choice, so a tap is never
 * swallowed silently.
 *
 * [onCreateCategory] carries WHICH kind was chosen rather than a parent id,
 * because at this point there is no parent yet — picking one is a field on the
 * form the choice opens. Collapsing the two options into one call would throw
 * away the only thing the sheet was asked.
 */
@Composable
fun CategoriesRoute(
    modifier: Modifier = Modifier,
    onEditCategory: (String) -> Unit = {},
    onCreateCategory: (CategoryCreationKind) -> Unit = {},
    viewModel: CategoriesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CategoriesScreen(
        state = state,
        onTabSelect = viewModel::onTabSelect,
        onToggleGroup = viewModel::onToggleGroup,
        onRowClick = onEditCategory,
        onArchiveClick = viewModel::onArchiveClick,
        onAddClick = viewModel::onAddClick,
        onDismissDialog = viewModel::onDismissDialog,
        onConfirmArchive = viewModel::onConfirmArchive,
        onAddRoot = {
            viewModel.onDismissDialog()
            onCreateCategory(CategoryCreationKind.Root)
        },
        onAddChild = {
            viewModel.onDismissDialog()
            onCreateCategory(CategoryCreationKind.Nested)
        },
        modifier = modifier,
    )
}
