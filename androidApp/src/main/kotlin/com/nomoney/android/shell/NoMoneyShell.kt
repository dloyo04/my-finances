package com.nomoney.android.shell

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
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
import com.adamglin.phosphoricons.regular.Plus
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.barActionIconSize
import com.nomoney.feature.categories.CategoryCreationKind
import com.nomoney.ui.button.FilledIconButton
import com.nomoney.ui.dock.NoMoneyDock
import com.nomoney.ui.dock.DockItem
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.color.onColorFor
import kotlinx.serialization.Serializable

/**
 * The shell's top-level routes. Serializable objects rather than strings: the
 * library resolves them by type, so a typo is a compile error instead of a
 * destination that silently never matches.
 */
@Serializable
data object DashboardRoute

@Serializable
data object PendingDraftsRoute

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
data object CategoriesRoute

/** The category create/edit form, in edit mode for an existing category. */
@Serializable
data class CategoryEditRoute(val categoryId: String)

/**
 * The category create form for a ROOT category — its [kindName] is
 * the category kind's name as a plain string, never the domain enum itself, so
 * no `kotlinx.serialization` annotation ever reaches a shared domain type. What
 * the string meant is read back by the categories feature, which owns that
 * vocabulary — this file only knows it has one to hand over.
 */
@Serializable
data class CategoryCreateRootRoute(val kindName: String)

/** The category create form for a NESTED category — no kind to carry; it inherits its parent's. */
@Serializable
data object CategoryCreateNestedRoute

/**
 * The income sources tab. A `data object` like [CategoriesRoute] — there is
 * no per-instance data to carry, and it renders through the More menu rather
 * than the dock, same as [SettingsRoute].
 */
@Serializable
data object SourcesRoute

/** The income source create/edit form, in edit mode for an existing source. */
@Serializable
data class SourceEditRoute(val sourceId: String)

/**
 * The income source create form. A `data object`, unlike the category create
 * routes: a new source has no kind or parent to choose, so there is nothing to
 * carry.
 */
@Serializable
data object SourceCreateRoute

@Serializable
data object SettingsRoute

@Serializable
data object ConverterRoute

@Serializable
data object AccountsRoute

@Serializable
data object BackupRoute

@Serializable
data object BudgetsRoute

@Serializable
data object ReportsRoute

@Serializable
data object RecurringRoute

@Serializable
data object GoalsRoute

@Serializable
data object DebtsRoute

@Serializable
data object ShoppingListRoute

@Serializable
data class QuickEntryNavRoute(
    val mode: String = "EXPENSE",
    val amount: String = "",
    val currency: String = "USD",
    val categoryName: String? = null,
    val accountName: String? = null,
    val note: String? = null,
    val draftId: String? = null,
)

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
 * A management destination with no screen of its own yet. Carries the key so
 * the placeholder can name which one it is standing in for — see
 * [ShellDestinationKey].
 */
@Serializable
data class ComingSoonRoute(val key: ShellDestinationKey)

/**
 * One dock destination paired with the route it opens.
 *
 * [route] is `Any` because that is the navigation library's own signature for a
 * type-safe route — it recovers the concrete type through the serializer, so a
 * narrower type here would buy nothing and force a cast at the call site. It is
 * NULLABLE for exactly one slot: "Más" opens a sheet over the current screen
 * rather than navigating anywhere, so it has a dock presence and no route.
 */
data class ShellDestination(val label: String, val icon: ImageVector, val route: Any?)

/**
 * The dock's destinations, in display order. The list is the single source: the
 * dock renders it, the [NavHost] registers it, and the highlight indexes into
 * it, so the three cannot drift apart.
 *
 * FOUR entries, not five: the centre FAB is a slot the dock paints between
 * index 1 and 2, never a [DockItem], so it consumes no index and the highlight
 * arithmetic stays honest.
 *
 * Movimientos is deliberately absent. It is still a registered destination —
 * the Dashboard's "Ver todos" is its entrance now — but it is no longer a tab,
 * because the reference dock has five slots and Cuentas and Reportes earned
 * two of them.
 */
val shellDestinations: List<ShellDestination> = listOf(
    ShellDestination(ShellLabels.HOME, ShellIcons.home, DashboardRoute),
    ShellDestination(ShellLabels.ACCOUNTS, ShellIcons.accounts, AccountsRoute),
    ShellDestination(ShellLabels.CONVERTER, ShellIcons.converter, ConverterRoute),
    ShellDestination(ShellLabels.MORE, ShellIcons.more, route = null),
)

/**
 * The [ShellDestination] currently on top of the back stack, or `null` while the
 * graph is still settling.
 *
 * Read from the back stack rather than from a remembered index, so the dock
 * cannot disagree with what is on screen: anything that navigates — a deep link,
 * the system back gesture, a button inside a tab — moves both at once.
 */
fun NavHostController.currentShellDestination(): ShellDestination? =
    shellDestinationFor(currentBackStackEntry)

/**
 * The dock slot a back-stack entry belongs to, or `null` for anything that is
 * not a dock destination.
 *
 * Matching on the route's CLASS is not enough here, and that is the whole
 * reason this exists: two slots — Cuentas and Reportes — are both a
 * [ComingSoonRoute], so a class comparison reports whichever comes first in
 * [shellDestinations] for both of them, and the highlight then sits on Cuentas
 * while Reportes is on screen. The key is what tells the two apart.
 */
private fun shellDestinationFor(entry: NavBackStackEntry?): ShellDestination? {
    val destination = entry?.destination ?: return null
    val comingSoonKey = if (destination.hasRoute(ComingSoonRoute::class)) {
        runCatching { entry.toRoute<ComingSoonRoute>().key }.getOrNull()
    } else {
        null
    }
    val directMatch = shellDestinations.firstOrNull { slot ->
        when (val route = slot.route) {
            null -> false
            is ComingSoonRoute -> comingSoonKey == route.key
            else -> destination.hasRoute(route::class)
        }
    }
    if (directMatch != null) return directMatch

    val isMoreOwnedRoute = destination.hasRoute(CategoriesRoute::class) ||
        destination.hasRoute(SourcesRoute::class) ||
        destination.hasRoute(SettingsRoute::class) ||
        destination.hasRoute(BackupRoute::class) ||
        destination.hasRoute(BudgetsRoute::class) ||
        destination.hasRoute(ReportsRoute::class) ||
        destination.hasRoute(RecurringRoute::class) ||
        destination.hasRoute(GoalsRoute::class) ||
        destination.hasRoute(DebtsRoute::class) ||
        destination.hasRoute(ShoppingListRoute::class)
    return if (isMoreOwnedRoute) shellDestinations.firstOrNull { it.route == null } else null
}

/**
 * The app shell: a [NavHost] of top-level destinations with the glass dock
 * floating over it.
 *
 * The tabs arrive as slots rather than being built here. The shell wires
 * navigation and nothing else — taking each screen as a parameter keeps the
 * feature modules out of this file, and lets its tests stand a fake in for any
 * of them.
 *
 * (Written "feature modules", not with a glob: Kotlin block comments NEST, so a
 * `/` followed by `*` inside a KDoc opens a comment level that never closes and
 * swallows the rest of the file.)
 *
 * [sources] and [sourceForm] follow the category pair: the list hands back its
 * add and row taps, which only the shell can turn into navigation, and the form
 * receives `onClose` and `onSaved`, both of which pop back to the list.
 *
 * The dock is drawn INSIDE the same [Box] as the content, not in a Scaffold
 * slot, because it is glass: it has to sit over the content it refracts. A
 * bottom bar that reserves layout space would leave nothing behind it to bend.
 *
 * [dashboard] and [movements] each receive an `onEntryClick: (String) -> Unit`
 * callback rather than the caller supplying one — the shell owns navigate
 * it is the only thing that knows [navController], so it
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
fun NoMoneyShell(
    dashboard: @Composable (
        onAddEntry: () -> Unit,
        onQuickAction: (mode: String) -> Unit,
        onConfirmBankDraft: (id: String, mode: String, amount: String, currency: String, bankName: String, note: String?) -> Unit,
        onEntryClick: (String) -> Unit,
        onSeeAllTransactions: () -> Unit,
        onOpenConverter: () -> Unit,
        onOpenAccounts: (currencyCode: String?) -> Unit,
        onOpenPendingDrafts: () -> Unit,
    ) -> Unit,
    movements: @Composable (onEntryClick: (String) -> Unit, onBack: (() -> Unit)?) -> Unit,
    settings: @Composable () -> Unit,
    categories: @Composable (onEditCategory: (String) -> Unit, onCreateCategory: (CategoryCreationKind) -> Unit) -> Unit,
    sources: @Composable (onAddClick: () -> Unit, onEditSource: (String) -> Unit) -> Unit,
    categoryForm: @Composable (
        categoryId: String?,
        creationKind: CategoryCreationKind?,
        onClose: () -> Unit,
        onSaved: () -> Unit,
    ) -> Unit,
    sourceForm: @Composable (sourceId: String?, onClose: () -> Unit, onSaved: () -> Unit) -> Unit,
    transactionDetail: @Composable (entryId: String, onBack: () -> Unit, onEdit: (String) -> Unit) -> Unit,
    editTransaction: @Composable (entryId: String, onBack: () -> Unit, onSaved: () -> Unit) -> Unit,
    converter: @Composable (onLogAmount: (String, String) -> Unit) -> Unit = {},
    accounts: @Composable (initialCurrencyFilter: String?, onCurrencyFilterConsumed: () -> Unit) -> Unit = { _, _ -> },
    backup: @Composable (onBack: () -> Unit) -> Unit = {},
    budgets: @Composable (onBack: () -> Unit) -> Unit = {},
    reports: @Composable (onBack: () -> Unit) -> Unit = {},
    recurring: @Composable (onBack: () -> Unit) -> Unit = {},
    goals: @Composable (onBack: () -> Unit) -> Unit = {},
    pendingDrafts: @Composable (onBack: () -> Unit, onConfirm: (QuickEntryNavRoute) -> Unit) -> Unit = { _, _ -> },
    debt: (@Composable (onBack: () -> Unit, onOpenLegacyMovements: () -> Unit, onEditEntry: (String) -> Unit) -> Unit)? = null,
    shoppingList: (@Composable (onBack: () -> Unit) -> Unit)? = null,
    quickEntry: @Composable (
        route: QuickEntryNavRoute,
        onClose: () -> Unit,
        onSaved: () -> Unit,
    ) -> Unit = { _, _, _ -> },
    initialLaunchAction: Any? = null,
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    val backStackEntry by navController.currentBackStackEntryAsState()
    var moreMenuOpen by rememberSaveable { mutableStateOf(false) }
    var pendingAccountsCurrency by rememberSaveable { mutableStateOf<String?>(null) }
    val moreIndex = shellDestinations.indexOfFirst { it.route == null }
    val routeIndex = shellDestinations.indexOf(shellDestinationFor(backStackEntry))
    // "Más" reads as selected for as long as its sheet is open, matching the
    // reference. It has no route to match on, so the highlight has to come
    // from the sheet's own state rather than from the back stack.
    val currentIndex = if (moreMenuOpen) moreIndex else routeIndex
    // A double tap must not stack two copies of the same detail entry —
    // `launchSingleTop` is what stops that, same reasoning `openTab` already
    // documents for tab switches below.
    val onEntryClick: (String) -> Unit = { entryId ->
        navController.navigate(TransactionDetailRoute(entryId)) { launchSingleTop = true }
    }
    val onEditEntry: (String) -> Unit = { entryId ->
        navController.navigate(EditTransactionRoute(entryId)) { launchSingleTop = true }
    }
    // Hidden ONLY on the edit form, not on the detail screen above it — the
    // dock branch below stays reversed from this specifically, everywhere else.
    // Every category and income source form route joins it for the same
    // reason: each is a modal creation-shaped flow, not a screen pushed deeper
    // within a tab.
    val isEditRoute = backStackEntry?.destination?.let { destination ->
        destination.hasRoute(EditTransactionRoute::class) ||
            destination.hasRoute(QuickEntryNavRoute::class) ||
            destination.hasRoute(CategoryEditRoute::class) ||
            destination.hasRoute(CategoryCreateRootRoute::class) ||
            destination.hasRoute(CategoryCreateNestedRoute::class) ||
            destination.hasRoute(SourceEditRoute::class) ||
            destination.hasRoute(SourceCreateRoute::class)
    } == true

    androidx.compose.runtime.LaunchedEffect(initialLaunchAction) {
        when (initialLaunchAction) {
            is QuickEntryNavRoute -> navController.navigate(initialLaunchAction) { launchSingleTop = true }
            ConverterRoute -> navController.openTab(ConverterRoute)
            AccountsRoute -> navController.openTab(AccountsRoute)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(motion.standard, easing = motion.enter)) +
                slideInVertically(tween(motion.standard, easing = motion.enter)) { it / 24 } },
            exitTransition = { fadeOut(tween(motion.quick, easing = motion.exit)) },
            popEnterTransition = { fadeIn(tween(motion.standard, easing = motion.enter)) +
                slideInVertically(tween(motion.standard, easing = motion.enter)) { -it / 24 } },
            popExitTransition = { fadeOut(tween(motion.quick, easing = motion.exit)) },
        ) {
            composable<DashboardRoute> {
                dashboard(
                    { navController.navigate(QuickEntryNavRoute()) { launchSingleTop = true } },
                    { mode -> navController.navigate(QuickEntryNavRoute(mode = mode)) { launchSingleTop = true } },
                    { id, mode, amount, currency, bankName, note ->
                        navController.navigate(
                            QuickEntryNavRoute(
                                mode = mode,
                                amount = amount,
                                currency = currency,
                                accountName = bankName,
                                note = note,
                                draftId = id,
                            ),
                        ) { launchSingleTop = true }
                    },
                    onEntryClick,
                    { navController.navigate(TransactionsSeeAllRoute) { launchSingleTop = true } },
                    { navController.openTab(ConverterRoute) },
                    { currencyCode ->
                        pendingAccountsCurrency = currencyCode
                        navController.openTab(AccountsRoute)
                    },
                    { navController.navigate(PendingDraftsRoute) { launchSingleTop = true } },
                )
            }
            composable<PendingDraftsRoute> {
                pendingDrafts(
                    { navController.popBackStack() },
                    { route -> navController.navigate(route) { launchSingleTop = true } },
                )
            }
            composable<AccountsRoute> {
                accounts(pendingAccountsCurrency) { pendingAccountsCurrency = null }
            }
            composable<BackupRoute> { backup { navController.popBackStack() } }
            composable<BudgetsRoute> { budgets { navController.popBackStack() } }
            composable<ReportsRoute> { reports { navController.popBackStack() } }
            composable<RecurringRoute> { recurring { navController.popBackStack() } }
            composable<GoalsRoute> { goals { navController.popBackStack() } }
            composable<ConverterRoute> {
                converter { amount, currency ->
                    navController.navigate(
                        QuickEntryNavRoute(mode = "EXPENSE", amount = amount, currency = currency),
                    ) { launchSingleTop = true }
                }
            }
            composable<QuickEntryNavRoute> { entry ->
                val route = entry.toRoute<QuickEntryNavRoute>()
                quickEntry(
                    route,
                    { navController.popBackStack() },
                    { navController.popBackStack() },
                )
            }
            composable<DebtsRoute> {
                debt?.invoke(
                    { navController.popBackStack() },
                    { navController.navigate(TransactionsSeeAllRoute) { launchSingleTop = true } },
                    onEditEntry,
                )
            }
            composable<ShoppingListRoute> {
                shoppingList?.invoke { navController.popBackStack() }
            }
            composable<MovementsRoute> { movements(onEntryClick, null) }
            composable<TransactionsSeeAllRoute> { movements(onEntryClick) { navController.popBackStack() } }
            composable<SettingsRoute> { settings() }
            composable<SourcesRoute> {
                sources(
                    { navController.navigate(SourceCreateRoute) { launchSingleTop = true } },
                    { sourceId -> navController.navigate(SourceEditRoute(sourceId)) { launchSingleTop = true } },
                )
            }
            composable<SourceEditRoute> { sourceEditBackStackEntry ->
                val route = sourceEditBackStackEntry.toRoute<SourceEditRoute>()
                sourceForm(route.sourceId, { navController.popBackStack() }, { navController.popBackStack() })
            }
            composable<SourceCreateRoute> {
                sourceForm(null, { navController.popBackStack() }, { navController.popBackStack() })
            }
            composable<CategoriesRoute> {
                categories(
                    { categoryId ->
                        navController.navigate(CategoryEditRoute(categoryId)) { launchSingleTop = true }
                    },
                    { creationKind ->
                        when (creationKind) {
                            is CategoryCreationKind.Root -> navController.navigate(
                                CategoryCreateRootRoute(kindName = creationKind.kind.name),
                            ) { launchSingleTop = true }
                            CategoryCreationKind.Nested -> navController.navigate(CategoryCreateNestedRoute) {
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
            composable<CategoryEditRoute> { categoryEditBackStackEntry ->
                val route = categoryEditBackStackEntry.toRoute<CategoryEditRoute>()
                categoryForm(route.categoryId, null, { navController.popBackStack() }, { navController.popBackStack() })
            }
            composable<CategoryCreateRootRoute> { categoryCreateBackStackEntry ->
                val route = categoryCreateBackStackEntry.toRoute<CategoryCreateRootRoute>()
                val creationKind = CategoryCreationKind.rootOf(route.kindName)
                categoryForm(null, creationKind, { navController.popBackStack() }, { navController.popBackStack() })
            }
            composable<CategoryCreateNestedRoute> {
                categoryForm(
                    null,
                    CategoryCreationKind.Nested,
                    { navController.popBackStack() },
                    { navController.popBackStack() },
                )
            }
            composable<ComingSoonRoute> { comingSoonBackStackEntry ->
                val route = comingSoonBackStackEntry.toRoute<ComingSoonRoute>()
                ComingSoonScreen(
                    title = titleFor(route.key),
                    icon = ShellIcons.forDestination(route.key),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<TransactionDetailRoute> { detailBackStackEntry ->
                val route = detailBackStackEntry.toRoute<TransactionDetailRoute>()
                transactionDetail(route.entryId, { navController.popBackStack() }, onEditEntry)
            }
            composable<EditTransactionRoute> { editBackStackEntry ->
                val route = editBackStackEntry.toRoute<EditTransactionRoute>()
                editTransaction(route.entryId, { navController.popBackStack() }, { navController.popBackStack() })
            }
        }

        // Renders on every route EXCEPT the form routes `isEditRoute` names —
        // the transaction edit form and every category and income source form:
        // detail stays a screen
        // pushed deeper within a tab, following the list screen's precedent of
        // keeping the dock visible — but the edit form is a modal creation-shaped
        // flow, same as AddEntry, and a visible tab bar over a dirty form is a
        // one-tap silent-data-loss path the discard-confirm dialog cannot catch.
        if (!isEditRoute) {
            NoMoneyDock(
                items = shellDestinations.map { DockItem(label = it.label, icon = it.icon) },
                // -1 while the graph settles, which the dock renders as "nothing
                // selected" rather than throwing — see its own contract.
                selectedIndex = currentIndex,
                onSelect = { index ->
                    val route = shellDestinations[index].route
                    // The only slot without a route opens the sheet instead of
                    // navigating; every other tap closes it first, so the sheet
                    // never survives a tab change underneath it.
                    if (route == null) {
                        moreMenuOpen = true
                    } else {
                        moreMenuOpen = false
                        // Cuentas and Reportes share ONE destination, so the
                        // tab switch's save/restore — filed under that
                        // destination's id — would hand whichever is visited
                        // second the first one's key.
                        when (route) {
                            is ComingSoonRoute -> navController.openPlaceholder(route.key)
                            else -> navController.openTab(route)
                        }
                    }
                },
                center = {
                    NoMoneyFabSlot(
                        onClick = {
                            moreMenuOpen = false
                            navController.navigate(QuickEntryNavRoute()) { launchSingleTop = true }
                        },
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
            )
        }

        // Drawn LAST inside the Box so its scrim covers the dock too: a menu
        // whose scrim stopped short of the navigation it was opened from would
        // let the user tab away with the sheet still up.
        MoreMenuSheet(
            visible = moreMenuOpen,
            entries = moreMenuEntries(
                includeDebts = debt != null,
                includeShoppingList = shoppingList != null,
            ),
            onSelect = { key ->
                // Dismiss BEFORE navigating, never after: the sheet animates
                // out over the screen it was opened from, and reversing the
                // order plays that exit over the destination instead.
                moreMenuOpen = false
                when (key) {
                    ShellDestinationKey.SETTINGS -> navController.openTab(SettingsRoute)
                    ShellDestinationKey.CATEGORIES -> navController.openTab(CategoriesRoute)
                    ShellDestinationKey.INCOME_SOURCES -> navController.openTab(SourcesRoute)
                    ShellDestinationKey.EXCHANGE_RATES -> navController.openTab(ConverterRoute)
                    ShellDestinationKey.ACCOUNTS -> navController.openTab(AccountsRoute)
                    ShellDestinationKey.BACKUP -> navController.navigate(BackupRoute) { launchSingleTop = true }
                    ShellDestinationKey.BUDGETS -> navController.navigate(BudgetsRoute) { launchSingleTop = true }
                    ShellDestinationKey.DEBTS -> if (debt != null) navController.navigate(DebtsRoute) { launchSingleTop = true }
                    ShellDestinationKey.SHOPPING_LIST -> if (shoppingList != null) navController.navigate(ShoppingListRoute) { launchSingleTop = true }
                    ShellDestinationKey.REPORTS -> navController.navigate(ReportsRoute) { launchSingleTop = true }
                    ShellDestinationKey.RECURRING -> navController.navigate(RecurringRoute) { launchSingleTop = true }
                    ShellDestinationKey.GOALS -> navController.navigate(GoalsRoute) { launchSingleTop = true }
                    ShellDestinationKey.PENDING_DRAFTS -> navController.navigate(PendingDraftsRoute) { launchSingleTop = true }
                }
            },
            onOpenSettings = {
                moreMenuOpen = false
                navController.openTab(SettingsRoute)
            },
            onDismiss = { moreMenuOpen = false },
        )
    }
}

/**
 * The dock's centre affordance: a placeholder, deliberately.
 *
 * The reference draws NoMoney the mascot here as inline vector paths, and the
 * slot exists so the dock's arithmetic is already right when he arrives. What
 * is missing is not the artwork but the DESTINATION — the Add Entry screen has
 * not been built — and a control that opens nothing is worse than one that
 * plainly reads as unfinished. [onClick] is wired through rather than omitted
 * so the day that screen lands, only the call site changes.
 */
@Composable
private fun NoMoneyFabSlot(onClick: () -> Unit) {
    // Neutral elevated circle matching the Nothing OS mockup (`.dock-fab`), so
    // Signal Red stays reserved exclusively for the active navigation circle.
    FilledIconButton(
        icon = PhosphorIcons.Regular.Plus,
        contentDescription = ShellLabels.ADD_ENTRY_CONTENT_DESCRIPTION,
        onClick = onClick,
        containerColor = NoMoneyTheme.colors.surface3,
        size = fabSlotSize,
        glyphSize = fabGlyphSize,
    )
}

/**
 * Transcribed from `MenuMas.dc.html`, whose centre slot is 52 square with the
 * mascot drawn at 47 inside it. The glyph standing in for him is smaller than
 * that on purpose — a plus sign scaled to a mascot's footprint reads as a
 * button that lost its icon.
 */
private val fabSlotSize: Dp = 52.dp
private val fabGlyphSize: Dp = barActionIconSize

/**
 * Opens a slot that has no screen behind it yet.
 *
 * Everything [openTab] does except restore: Cuentas and Reportes are both a
 * [ComingSoonRoute], and saved state is filed under a DESTINATION's id, not
 * under its arguments — so restoring would hand the second slot the first
 * one's key and leave the user looking at the screen they just left.
 *
 * Nothing is lost by skipping it. These slots hold a placeholder with no state
 * to carry, which is exactly why they are still placeholders.
 */
private fun NavHostController.openPlaceholder(key: ShellDestinationKey) {
    navigate(ComingSoonRoute(key)) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = false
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
        popUpTo(graph.findStartDestination().id) { saveState = false }
        launchSingleTop = true
        restoreState = false
    }
}
