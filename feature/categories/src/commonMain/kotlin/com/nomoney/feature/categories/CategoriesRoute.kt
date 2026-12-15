package com.nomoney.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import org.koin.compose.viewmodel.koinViewModel

/**
 * The container half: resolves the ViewModel and hands its state to
 * [CategoriesScreen]. Same container/presentational split every other feature
 * module in this repo uses.
 *
 * [onEditCategory] and [onCreateCategory] are hoisted to the caller rather than
 * handled here, because only the shell knows how to push a destination. Neither
 * has a default: the sheet closes on a choice either way, so a no-op would let
 * a user pick "categoría raíz", watch the sheet disappear, and land nowhere —
 * a swallowed tap wearing the animation of a handled one.
 *
 * [onCreateCategory] carries WHICH kind was chosen rather than a parent id,
 * because at this point there is no parent yet — picking one is a field on the
 * form the choice opens. Collapsing the two options into one call would throw
 * away the only thing the sheet was asked.
 */
@Composable
fun CategoriesRoute(
    onEditCategory: (String) -> Unit,
    onCreateCategory: (CategoryCreationKind) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoriesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current

    CategoriesScreen(
        state = state,
        onTabSelect = viewModel::onTabSelect,
        onToggleGroup = viewModel::onToggleGroup,
        onRowClick = onEditCategory,
        onArchiveClick = viewModel::onArchiveClick,
        onAddClick = viewModel::onAddClick,
        onDismissDialog = viewModel::onDismissDialog,
        onConfirmArchive = { categoryId ->
            viewModel.onConfirmArchive(categoryId)
            feedback.delete("Categoría archivada")
        },
        onAddRootChosen = viewModel::onAddRootChosen,
        onRootKindChosen = { kind ->
            viewModel.onRootKindChosen()
            onCreateCategory(CategoryCreationKind.Root(kind))
        },
        onBackToAddChoice = viewModel::onBackToAddChoice,
        onAddChild = {
            viewModel.onDismissDialog()
            onCreateCategory(CategoryCreationKind.Nested)
        },
        modifier = modifier,
    )
}
