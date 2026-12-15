package com.nomoney.feature.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feature's entry point for creating or editing one category: the
 * container half of the container/presentational split, with
 * [CategoryEditScreen] as the presentational half — the same shape
 * [CategoriesRoute] and `EditTransactionRoute` already use.
 *
 * [categoryId] is `null` for a create flow; [creationKind] carries what the
 * two-step add sheet decided and is only read in that case. Both are handed
 * to [CategoryEditViewModel] as Koin parameters, the same idiom
 * `TransactionDetailRoute`/`EditTransactionRoute` already use for an `entryId`
 * no `get()` call can resolve.
 *
 * [onSaved] fires once [CategoryEditUiState.saved] turns true, via
 * [LaunchedEffect] rather than a direct call inside `onSave()` — only a
 * composable can react to a `StateFlow` value without polling, the same
 * reasoning `EditTransactionRoute` documents for its own terminal state.
 */
@Composable
fun CategoryEditRoute(
    categoryId: String? = null,
    creationKind: CategoryCreationKind? = null,
    onClose: () -> Unit = {},
    onSaved: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CategoryEditViewModel = koinViewModel { parametersOf(categoryId, creationKind) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }
    LaunchedEffect(state.refusalMessage) {
        state.refusalMessage?.let { feedback.error(it) }
    }

    CategoryEditScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onIconSelect = viewModel::onIconSelect,
        onColorSelect = viewModel::onColorSelect,
        onParentRowClick = viewModel::onParentRowClick,
        onParentSelect = viewModel::onParentSelect,
        onDismissParentPicker = viewModel::onDismissParentPicker,
        onClose = onClose,
        onSave = viewModel::onSave,
        modifier = modifier,
    )
}
