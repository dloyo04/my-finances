package com.myfinances.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myfinances.android.catalog.ComponentCatalog
import com.myfinances.android.shell.BiyuyoShell
import com.myfinances.android.catalog.BackgroundStyle
import com.myfinances.android.catalog.catalogPalettes
import com.myfinances.android.startup.StartupState
import com.myfinances.android.startup.StartupViewModel
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalBiyuyoColors
import com.myfinances.designsystem.LocalBiyuyoSemanticColors
import com.myfinances.designsystem.background.biyuyoMeshBackground
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.feature.ledger.DashboardRoute
import com.myfinances.feature.ledger.TransactionsListRoute
import com.myfinances.feature.onboarding.OnboardingRoute
import com.myfinances.feature.onboarding.OnboardingViewModel
import com.myfinances.ui.button.FilledButton
import com.myfinances.uiglass.biyuyoGlassSource
import com.myfinances.uiglass.rememberBiyuyoBackdrop
import com.myfinances.uiglass.rememberGlassSurfaceStyle
import org.koin.compose.viewmodel.koinViewModel

/**
 * Main entry Activity, and the app's only composition root.
 *
 * It owns two things a screen never should: which surface tier is in force, and
 * which of the app's two entry points is showing. The second is the first-run
 * gate — onboarding sits BEFORE the shell rather than inside it, because a user
 * with no account has nothing for the dock's destinations to show.
 *
 * The dev component catalog ([ComponentCatalog]) still lives under the last tab
 * as the palette and tier workbench; it leaves once the real settings screen
 * arrives.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var glassOn by remember { mutableStateOf(true) }
            // Light first, matching the theme default — the catalog switch is
            // what exercises dark, not the device setting.
            var darkTheme by remember { mutableStateOf(false) }
            var paletteIndex by remember { mutableIntStateOf(0) }
            var backgroundStyle by remember { mutableStateOf(BackgroundStyle.Mesh) }

            val palette = catalogPalettes[paletteIndex]
            val paletteColors = palette.colors(darkTheme)

            // One backdrop shared by every glass surface on screen; the glass
            // style resolves its tier from device GPU capabilities, degrading
            // to the solid default when unsupported. The theme background is
            // drawn opaquely INTO the captured layer (glass guide Rule 5) so
            // the glass never samples transparent pixels.
            val backdrop = rememberBiyuyoBackdrop(backgroundColor = paletteColors.background)
            val glassStyle = rememberGlassSurfaceStyle(backdrop)
            val surfaceStyle = if (glassOn) glassStyle else SolidSurfaceStyle

            BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = surfaceStyle) {
                // The candidate palette overrides the theme's own color locals.
                // Exploration wiring only — the chosen palette gets written
                // into `:core:designsystem` instead of injected here.
                CompositionLocalProvider(
                    LocalBiyuyoColors provides paletteColors,
                    LocalBiyuyoSemanticColors provides palette.semantic(darkTheme),
                ) {
                    val startupViewModel: StartupViewModel = koinViewModel()
                    val startup by startupViewModel.state.collectAsStateWithLifecycle()

                    when (startup) {
                        // Not a spinner. The answer arrives in one database read,
                        // and a spinner that flashes for 40ms is more noticeable
                        // than an empty themed surface that becomes the app.
                        StartupState.Loading -> Box(modifier = Modifier.fillMaxSize())

                        StartupState.Failed -> StartupFailure(onRetry = startupViewModel::resolve)

                        StartupState.FirstRun -> {
                            // Hoisted here rather than left to `OnboardingRoute`'s own
                            // default: the system back gesture is an Android platform
                            // concern (`BackHandler` is Android-only, and this module
                            // also builds for iOS), so ONLY the composition root may
                            // know about it. Gating on `state.canGoBack` is what stops
                            // a back-press on Welcome from being swallowed instead of
                            // exiting the app, since Welcome has no earlier step.
                            val onboardingViewModel: OnboardingViewModel = koinViewModel()
                            val onboardingState by onboardingViewModel.state.collectAsStateWithLifecycle()
                            BackHandler(enabled = onboardingState.canGoBack) {
                                onboardingViewModel.goBack()
                            }
                            // The mesh background AND the glass capture mark both
                            // live HERE, not inside `OnboardingScreen`: `core/ui-glass`
                            // is an `androidApp`-only concern ("only the app selects
                            // it" — AGENTS.md), and `feature:onboarding` never depends
                            // on it. Without this wrapper, every glass surface inside
                            // the wizard was sampling a backdrop nobody had ever
                            // painted into — reading as flat/solid regardless of
                            // `glassOn`. Sibling boxes, not nested: the source layer
                            // is `matchParentSize()` and paints nothing interactive, so
                            // the glass never tries to sample the very content drawn on
                            // top of it (same shape as `ComponentCatalog`'s own root).
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .biyuyoGlassSource(backdrop)
                                        .background(BiyuyoTheme.colors.background)
                                        .biyuyoMeshBackground(darkTheme),
                                )
                                OnboardingRoute(
                                    onFinished = startupViewModel::resolve,
                                    darkTheme = darkTheme,
                                    viewModel = onboardingViewModel,
                                )
                            }
                        }

                        // Wrapped in the SAME sibling `biyuyoGlassSource`+mesh `Box`
                        // the `FirstRun` branch above already uses — additive only,
                        // nothing about `FirstRun`'s own wrapper changes. Before this,
                        // `Ready` rendered `BiyuyoShell` directly with no glass-backdrop
                        // wrapper at all, so every glass surface inside it (the dock,
                        // the dashboard's own cards) was sampling a backdrop nobody
                        // had ever painted into — reading as flat/solid regardless of
                        // `glassOn`, exactly the defect `FirstRun`'s own comment
                        // documents for the wizard.
                        StartupState.Ready -> Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .biyuyoGlassSource(backdrop)
                                    .background(BiyuyoTheme.colors.background)
                                    .biyuyoMeshBackground(darkTheme),
                            )
                            BiyuyoShell(
                                dashboard = { onEntryClick -> DashboardRoute(onEntryClick = onEntryClick) },
                                movements = { onEntryClick -> TransactionsListRoute(onEntryClick = onEntryClick) },
                                // The component catalog keeps its home under the last
                                // tab: it is the palette/tier workbench, and it stays
                                // reachable until the shell has real screens to compare
                                // against.
                                settings = {
                                    ComponentCatalog(
                                        backdrop = backdrop,
                                        glassOn = glassOn,
                                        onToggleGlass = { glassOn = it },
                                        darkTheme = darkTheme,
                                        onToggleTheme = { darkTheme = it },
                                        meshColors = palette.meshFor(darkTheme),
                                        accent = palette.accent(darkTheme),
                                        paletteIndex = paletteIndex,
                                        onSelectPalette = { paletteIndex = it },
                                        backgroundStyle = backgroundStyle,
                                        onSelectBackground = { backgroundStyle = it },
                                    )
                                },
                                // Temporary: the real screen is Slice 5 PR4. A
                                // placeholder here — rather than leaving the
                                // route unreachable — is what lets THIS PR ship
                                // a working tap on its own, verified end to end,
                                // with the swap to the real screen a self-
                                // contained follow-up.
                                transactionDetail = { entryId, onBack ->
                                    TransactionDetailPlaceholder(entryId = entryId, onBack = onBack)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Stands in for the real Transaction Detail screen (Slice 5 PR4) so the
 * navigation route landed by this PR has somewhere real to go — a route with
 * no destination is not verifiably reachable. [onBack] wires the top bar's
 * back action to [BiyuyoShell]'s `popBackStack()`, same shape [StartupFailure]
 * gives its retry action.
 */
@Composable
private fun TransactionDetailPlaceholder(entryId: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = "Detalle: $entryId",
            style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurface),
        )
        FilledButton(label = "Volver", onClick = onBack)
    }
}

/**
 * Shown when startup could not read the database.
 *
 * It offers a retry rather than only naming the problem: the failures this covers
 * are transient far more often than they are terminal, and an error screen whose
 * only exit is force-quitting the app is the blank screen again with words on it.
 */
@Composable
private fun StartupFailure(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = "No pudimos abrir tus datos",
            style = BiyuyoTheme.typography.title.copy(color = BiyuyoTheme.colors.onSurface),
        )
        BasicText(
            text = "Probá de nuevo. Si sigue fallando, reiniciá la aplicación.",
            style = BiyuyoTheme.typography.body.copy(color = BiyuyoTheme.colors.onSurfaceVariant),
        )
        FilledButton(label = "Reintentar", onClick = onRetry)
    }
}

