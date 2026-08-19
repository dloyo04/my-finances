package com.myfinances.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The container half: resolves the ViewModel and hands its state to
 * [SettingsScreen]. Same container/presentational split every other feature
 * module in this repo uses.
 *
 * It takes no navigation callbacks at all, which is the whole shape of this
 * screen: it is a leaf. Everything reachable from the "Más" menu is reachable
 * from the menu, not from here — see [SettingsScreen]'s own note on why this
 * is not a second copy of it.
 */
@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SettingsScreen(state = state, modifier = modifier)
}
