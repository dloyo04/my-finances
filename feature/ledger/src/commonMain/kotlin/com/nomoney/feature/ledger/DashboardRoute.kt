package com.nomoney.feature.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
 *
 * [onEntryClick] defaults to a no-op the same way, and stays a narrow `(String) -> Unit` rather
 * than a `NavHostController` — this module gains no navigation dependency, per design D4; the
 * navigate call itself lives in `androidApp`'s shell.
 *
 * [onSeeAllTransactions] follows the same no-navigation-dependency shape: the shell decides what
 * "see all" pushes (a Movimientos instance with a back affordance), this module only reports the tap.
 */
@Composable
fun DashboardRoute(
    onAddEntry: () -> Unit = {},
    onQuickAction: (mode: String) -> Unit = { onAddEntry() },
    onEntryClick: (String) -> Unit = {},
    onSeeAllTransactions: () -> Unit = {},
    onOpenConverter: () -> Unit = {},
    onOpenAccounts: (currencyCode: String?) -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    pagoMovilProfiles: List<DashboardPagoMovilItem> = emptyList(),
    onCopyText: (String) -> Unit = {},
    onOpenPendingDrafts: () -> Unit = {},
    pendingBankDrafts: List<DashboardBankDraftItem> = emptyList(),
    onConfirmBankDraft: (DashboardBankDraftItem) -> Unit = {},
    onDismissBankDraft: (String) -> Unit = {},
    ratesStrip: DashboardRatesStrip? = null,
    profiles: List<DashboardProfileOption> = emptyList(),
    activeProfileId: String? = null,
    onSelectProfile: (String?) -> Unit = {},
    onCreateProfile: (name: String, defaultCurrency: String) -> Unit = { _, _ -> },
    onArchiveProfile: (String) -> Unit = {},
    loadingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DashboardScreen(
        state = state,
        onRetry = viewModel::retry,
        onAddEntry = onAddEntry,
        onQuickAction = onQuickAction,
        onEntryClick = onEntryClick,
        onSeeAllTransactions = onSeeAllTransactions,
        onOpenConverter = onOpenConverter,
        onOpenAccounts = onOpenAccounts,
        onTogglePrivacy = onTogglePrivacy,
        pagoMovilProfiles = pagoMovilProfiles,
        onCopyText = onCopyText,
        onOpenPendingDrafts = onOpenPendingDrafts,
        pendingBankDrafts = pendingBankDrafts,
        onConfirmBankDraft = onConfirmBankDraft,
        onDismissBankDraft = onDismissBankDraft,
        ratesStrip = ratesStrip,
        profiles = profiles,
        activeProfileId = activeProfileId,
        onSelectProfile = onSelectProfile,
        onCreateProfile = onCreateProfile,
        onArchiveProfile = onArchiveProfile,
        loadingContent = loadingContent,
        modifier = modifier,
    )
}
