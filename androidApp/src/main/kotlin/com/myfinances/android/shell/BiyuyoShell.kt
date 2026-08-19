package com.myfinances.android.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.SlidersHorizontal
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.dock.BiyuyoDock
import com.myfinances.ui.dock.DockItem
import kotlinx.serialization.Serializable

/**
 * The shell's top-level routes. Serializable objects rather than strings: the
 * library resolves them by type, so a typo is a compile error instead of a
 * destination that silently never matches.
 */
@Serializable
data object DashboardRoute

@Serializable
data object MovementsRoute

/**
 * The full movements list, pushed on top of Dashboard when its "Ver todos" affordance is tapped.
 * Deliberately NOT in [shellDestinations] — same reasoning as [TransactionDetailRoute]: it is a
 * screen pushed deeper within a tab, not a tab of its own, so it renders the same
 * [TransactionsListRoute] the [MovementsRoute] tab does, only with a non-null `onBack`.
 */
@Serializable
data object TransactionsSeeAllRoute

@Serializable
data object SettingsRoute

/**
 * The read-only transaction detail screen, pushed on top of whichever tab an
 * entry was tapped from. Deliberately NOT in [shellDestinations] — it is not
 * a tab, it is a screen pushed deeper within one, so the dock's highlight
 * list and index stay in sync by construction (design's navigation contract).
 */
@Serializable
data class TransactionDetailRoute(val entryId: String)

/**
 * The Edit Transaction form, pushed on top of [TransactionDetailRoute] when its pencil
 * affordance is tapped. Deliberately NOT in [shellDestinations] for the same reason
 * [TransactionDetailRoute] is not — it is a form pushed deeper within a tab, not a tab of its own.
 */
@Serializable
data class EditTransactionRoute(val entryId: String)

/**
 * One dock destination paired with the route it opens.
 *
 * [route] is `Any` because that is the navigation library's own signature for a
 * type-safe route — it recovers the concrete type through the serializer, so a
 * narrower type here would buy nothing and force a cast at the call site.
 */
data class ShellDestination(val label: String, val icon: ImageVector, val route: Any)

/**
 * The dock's destinations, in display order. The list is the single source: the
 * dock renders it, the [NavHost] registers it, and the highlight indexes into
 * it, so the three cannot drift apart.
 */
val shellDestinations: List<ShellDestination> = listOf(
    ShellDestination("Inicio", PhosphorIcons.Regular.House, DashboardRoute),
    ShellDestination("Movimientos", PhosphorIcons.Regular.ArrowsLeftRight, MovementsRoute),
    ShellDestination("Ajustes", PhosphorIcons.Regular.SlidersHorizontal, SettingsRoute),
)

/**
 * The [ShellDestination] currently on top of the back stack, or `null` while the
 * graph is still settling.
 *
 * Read from the back stack rather than from a remembered index, so the dock
 * cannot disagree with what is on screen: anything that navigates — a deep link,
 * the system back gesture, a button inside a tab — moves both at once.
 */
fun NavHostController.currentShellDestination(): ShellDestination? {
    val destination = currentBackStackEntry?.destination ?: return null
    return shellDestinations.firstOrNull { destination.hasRoute(it.route::class) }
}

/**
 * The app shell: a [NavHost] of top-level destinations with the glass dock
 * floating over it.
 *
 * The tabs arrive as slots rather than being built here. Slice 3 wires
 * navigation, and the feature modules that fill these tabs do not exist yet —
 * taking them as parameters means the shell never grows a temporary placeholder
 * screen that would then need finding and deleting later.
 *
 * (Written "feature modules", not with a glob: Kotlin block comments NEST, so a
 * `/` followed by `*` inside a KDoc opens a comment level that never closes and
 * swallows the rest of the file.)
 *
 * The dock is drawn INSIDE the same [Box] as the content, not in a Scaffold
 * slot, because it is glass: it has to sit over the content it refracts. A
 * bottom bar that reserves layout space would leave nothing behind it to bend.
 *
 * [dashboard] and [movements] each receive an `onEntryClick: (String) -> Unit`
 * callback rather than the caller supplying one — the shell owns navigate
 * (design D4): it is the only thing that knows [navController], so it
 * constructs the callback that pushes [TransactionDetailRoute] and hands it
 * down, keeping the tabs' own feature modules free of any navigation
 * dependency. [dashboard] also receives an `onSeeAllTransactions: () -> Unit`
 * for the same reason: only the shell knows how to push [TransactionsSeeAllRoute].
 * [movements] receives an `onBack: (() -> Unit)?` rather than a plain
 * `() -> Unit` because this ONE composable slot renders both [MovementsRoute]
 * (the tab, no back affordance) and [TransactionsSeeAllRoute] (pushed, with
 * one) — the shell passes `null` for the former and a real pop for the
 * latter, so the tab's own feature module never grows a second copy of the
 * same screen. [transactionDetail] does not get this treatment for [onBack] —
 * that direction only ever pops — but it DOES get an `onEdit: (String) -> Unit`
 * for the same reason [onEntryClick] exists: only the shell knows how to push
 * [EditTransactionRoute]. [editTransaction] mirrors [transactionDetail]'s own
 * shape: it is a destination, not a source, of navigation, so it only needs
 * the `entryId` it was pushed with and ways back for both a discard and a save.
 */
@Composable
fun BiyuyoShell(
    dashboard: @Composable (onEntryClick: (String) -> Unit, onSeeAllTransactions: () -> Unit) -> Unit,
    movements: @Composable (onEntryClick: (String) -> Unit, onBack: (() -> Unit)?) -> Unit,
    settings: @Composable () -> Unit,
    transactionDetail: @Composable (entryId: String, onBack: () -> Unit, onEdit: (String) -> Unit) -> Unit,
    editTransaction: @Composable (entryId: String, onBack: () -> Unit, onSaved: () -> Unit) -> Unit,
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentIndex = shellDestinations.indexOfFirst { destination ->
        backStackEntry?.destination?.hasRoute(destination.route::class) == true
    }
    // A double tap must not stack two copies of the same detail entry —
    // `launchSingleTop` is what stops that, same reasoning `openTab` already
    // documents for tab switches below.
    val onEntryClick: (String) -> Unit = { entryId ->
        navController.navigate(TransactionDetailRoute(entryId)) { launchSingleTop = true }
    }
    val onEditEntry: (String) -> Unit = { entryId ->
        navController.navigate(EditTransactionRoute(entryId)) { launchSingleTop = true }
    }
    // D8: hidden ONLY on the edit form, not on the detail screen above it — the
    // dock branch below stays reversed from this specifically, everywhere else.
    val isEditRoute = backStackEntry?.destination?.hasRoute(EditTransactionRoute::class) == true

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable<DashboardRoute> {
                dashboard(onEntryClick) { navController.navigate(TransactionsSeeAllRoute) { launchSingleTop = true } }
            }
            composable<MovementsRoute> { movements(onEntryClick, null) }
            composable<TransactionsSeeAllRoute> { movements(onEntryClick) { navController.popBackStack() } }
            composable<SettingsRoute> { settings() }
            composable<TransactionDetailRoute> { detailBackStackEntry ->
                val route = detailBackStackEntry.toRoute<TransactionDetailRoute>()
                transactionDetail(route.entryId, { navController.popBackStack() }, onEditEntry)
            }
            composable<EditTransactionRoute> { editBackStackEntry ->
                val route = editBackStackEntry.toRoute<EditTransactionRoute>()
                editTransaction(route.entryId, { navController.popBackStack() }, { navController.popBackStack() })
            }
        }

        // Renders on every route EXCEPT EditTransactionRoute (D8, reversed from
        // Slice 5's own D7 for this one destination): detail stays a screen
        // pushed deeper within a tab, following the list screen's precedent of
        // keeping the dock visible — but the edit form is a modal creation-shaped
        // flow, same as AddEntry, and a visible tab bar over a dirty form is a
        // one-tap silent-data-loss path the discard-confirm dialog cannot catch.
        if (!isEditRoute) {
            BiyuyoDock(
                items = shellDestinations.map { DockItem(label = it.label, icon = it.icon) },
                // -1 while the graph settles, which the dock renders as "nothing
                // selected" rather than throwing — see its own contract.
                selectedIndex = currentIndex,
                onSelect = { index -> navController.openTab(shellDestinations[index].route) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = spacing.md, vertical = spacing.md),
            )
        }
    }
}

/**
 * Switches top-level tabs, which is NOT the same as pushing a screen.
 *
 * `launchSingleTop` stops a re-tap from burying a second copy of the tab; without
 * it the back gesture walks back through every tap. `popUpTo(start)` keeps the
 * stack from growing one entry per tab switch, and the `saveState`/`restoreState`
 * pair means leaving a tab and coming back returns it as it was rather than
 * rebuilt from scratch.
 */
private fun NavHostController.openTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
