package com.myfinances.feature.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The feature's entry point for creating or editing one income source: the
 * container half, with [SourceEditScreen] as the presentational half — the
 * same shape `CategoryEditRoute` uses for its own sibling form.
 *
 * [sourceId] is `null` for a create flow, handed to [SourceEditViewModel] as a
 * Koin parameter — the same idiom that ViewModel's sibling already uses for an
 * id no plain `get()` call can resolve.
 *
 * [onSaved] fires once [SourceEditUiState.saved] turns true, via
 * [LaunchedEffect] rather than a direct call inside `onSave()` — only a
 * composable can react to a `StateFlow` value without polling, the same
 * reasoning `CategoryEditRoute` documents for its own terminal state.
 */
@Composable
fun SourceEditRoute(
    sourceId: String? = null,
    onClose: () -> Unit = {},
    onSaved: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SourceEditViewModel = koinViewModel { parametersOf(sourceId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    SourceEditScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onIconSelect = viewModel::onIconSelect,
        onColorSelect = viewModel::onColorSelect,
        onSeparateContextChange = viewModel::onSeparateContextChange,
        onClose = onClose,
        onSave = viewModel::onSave,
        modifier = modifier,
    )
}
