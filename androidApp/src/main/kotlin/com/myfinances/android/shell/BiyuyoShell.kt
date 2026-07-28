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

@Serializable
data object SettingsRoute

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
 */
@Composable
fun BiyuyoShell(
    dashboard: @Composable () -> Unit,
    movements: @Composable () -> Unit,
    settings: @Composable () -> Unit,
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentIndex = shellDestinations.indexOfFirst { destination ->
        backStackEntry?.destination?.hasRoute(destination.route::class) == true
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable<DashboardRoute> { dashboard() }
            composable<MovementsRoute> { movements() }
            composable<SettingsRoute> { settings() }
        }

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
