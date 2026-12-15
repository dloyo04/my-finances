package com.nomoney.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The feature's entry point: the container half of the container/presentational
 * split, with [OnboardingScreen] as the presentational half.
 *
 * Everything that makes a screen hard to test lives here and nowhere else —
 * resolving the ViewModel, collecting its state, reporting completion upward.
 * [OnboardingScreen] stays a pure function of its arguments, which is why its
 * tests need neither Koin nor a database.
 *
 * The caller supplies [onFinished] rather than navigating itself: a feature that
 * knew where to go next would have to know about the shell, and the whole reason
 * one feature module never imports another is that it doesn't.
 */
@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    onRestoreBackup: (() -> Unit)? = null,
    restoreErrorMessage: String? = null,
    // Threaded explicitly rather than read ambiently, matching how
    // `androidApp`'s composition root already hands the same value to
    // `ComponentCatalog` — there is no dark/light CompositionLocal for a
    // screen to read on its own yet.
    darkTheme: Boolean = false,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    OnboardingScreen(
        state = state,
        onFormChange = viewModel::onFormChange,
        onStart = viewModel::goToCurrency,
        onCurrencyContinue = viewModel::goToAccountIntro,
        onAccountIntroContinue = viewModel::goToAccount,
        onAccountContinue = viewModel::goToSourceIntro,
        onSourceIntroContinue = viewModel::goToSource,
        onCreateSource = viewModel::finishSetup,
        onSkipSource = viewModel::skipSource,
        onRetry = viewModel::finishSetup,
        onContinue = onFinished,
        onRestoreBackup = onRestoreBackup,
        restoreErrorMessage = restoreErrorMessage,
        modifier = modifier,
        darkTheme = darkTheme,
    )
}
