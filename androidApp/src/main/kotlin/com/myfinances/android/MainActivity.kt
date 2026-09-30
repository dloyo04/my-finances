package com.myfinances.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myfinances.android.shell.BiyuyoShell
import com.myfinances.android.startup.StartupState
import com.myfinances.android.startup.StartupViewModel
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.background.biyuyoMeshBackground
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.feature.ledger.DashboardRoute
import com.myfinances.feature.ledger.EditTransactionRoute
import com.myfinances.feature.ledger.TransactionDetailRoute
import com.myfinances.feature.ledger.TransactionsListRoute
import com.myfinances.feature.onboarding.OnboardingRoute
import com.myfinances.feature.categories.CategoriesRoute
import com.myfinances.feature.categories.CategoryEditRoute
import com.myfinances.feature.sources.SourceEditRoute as SourceEditFeatureRoute
import com.myfinances.feature.sources.SourcesRoute as SourcesFeatureRoute
import com.myfinances.feature.settings.SettingsRoute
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
 * The dev component catalog is no longer routed: the real settings screen took
 * its place under the last destination, which is what it was always waiting
 * for. Its files stay in the tree for now rather than being deleted in the
 * same change that adds a screen — removing a workbench is the repo owner's
 * call, not a side effect of building something else.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // The device decides, now that the dev catalog's toggle is gone.
            // It used to default to light because the catalog switch was what
            // exercised dark; with the real settings screen in its place there
            // is nothing to flip, so following the system is the only sensible
            // source — and it is what a shipped app should have done anyway.
            val darkTheme = isSystemInDarkTheme()

            // Glass stays ON. It was a dev toggle, not a user setting: the
            // style already degrades to solid on its own when the device
            // cannot render it, which is the real fallback.
            val glassOn = true
            val paletteColors = if (darkTheme) darkBiyuyoColors else lightBiyuyoColors

            // One backdrop shared by every glass surface on screen; the glass
            // style resolves its tier from device GPU capabilities, degrading
            // to the solid default when unsupported. The theme background is
            // drawn opaquely INTO the captured layer (glass guide Rule 5) so
            // the glass never samples transparent pixels.
            val backdrop = rememberBiyuyoBackdrop(backgroundColor = paletteColors.background)
            val glassStyle = rememberGlassSurfaceStyle(backdrop)
            val surfaceStyle = if (glassOn) glassStyle else SolidSurfaceStyle

            BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = surfaceStyle) {
                run {
                    val startupViewModel: StartupViewModel = koinViewModel()
                    val startup by startupViewModel.state.collectAsStateWithLifecycle()

                    // Crossfaded rather than swapped. Retrying from a failure
                    // walks Failed -> Loading -> the app, and three screens
                    // replacing each other instantly reads as a flicker rather
                    // than as the retry the user just asked for.
                    val startupMotion = BiyuyoTheme.motion
                    Crossfade(
                        targetState = startup,
                        animationSpec = tween(startupMotion.standard, easing = startupMotion.enter),
                        label = "startup",
                    ) { startupState ->
                        when (startupState) {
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
                                    dashboard = { onEntryClick, onSeeAllTransactions ->
                                        DashboardRoute(
                                            onEntryClick = onEntryClick,
                                            onSeeAllTransactions = onSeeAllTransactions,
                                        )
                                    },
                                    movements = { onEntryClick, onBack ->
                                        TransactionsListRoute(onEntryClick = onEntryClick, onBack = onBack)
                                    },
                                    settings = { SettingsRoute() },
                                    categories = { onEditCategory, onCreateCategory ->
                                        CategoriesRoute(
                                            onEditCategory = onEditCategory,
                                            onCreateCategory = onCreateCategory,
                                        )
                                    },
                                    sources = { onAddClick, onEditSource ->
                                        SourcesFeatureRoute(onAddClick = onAddClick, onEditSource = onEditSource)
                                    },
                                    categoryForm = { categoryId, creationKind, onClose, onSaved ->
                                        CategoryEditRoute(
                                            categoryId = categoryId,
                                            creationKind = creationKind,
                                            onClose = onClose,
                                            onSaved = onSaved,
                                        )
                                    },
                                    sourceForm = { sourceId, onClose, onSaved ->
                                        SourceEditFeatureRoute(sourceId = sourceId, onClose = onClose, onSaved = onSaved)
                                    },
                                    transactionDetail = { entryId, onBack, onEdit ->
                                        TransactionDetailRoute(entryId = entryId, onBack = onBack, onEdit = onEdit)
                                    },
                                    editTransaction = { entryId, onBack, onSaved ->
                                        EditTransactionRoute(entryId = entryId, onBack = onBack, onSaved = onSaved)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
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

