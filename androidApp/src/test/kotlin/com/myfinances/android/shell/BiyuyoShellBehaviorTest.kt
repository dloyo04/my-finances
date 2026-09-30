package com.myfinances.android.shell

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.feature.categories.CategoryCreationKind
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shell owns navigation, which is behavior, so it gets behavior tests rather
 * than only a screenshot. What matters is not what a tab looks like but that the
 * dock and the back stack stay in agreement — the failure mode is a highlighted
 * tab showing another tab's content, which no single-frame screenshot catches.
 */
@RunWith(RobolectricTestRunner::class)
// A plain Application, not the manifest's `MyFinancesApplication`: that one
// calls `startKoin` and schedules background work in `onCreate`, which fails
// under Robolectric and leaks a started Koin container into the next test. The
// shell under test knows nothing about DI, so substituting it removes a
// dependency the subject does not have.
@Config(sdk = [34], application = Application::class)
// `assertDoesNotExist` carries no import on purpose: it is a MEMBER of
// `SemanticsNodeInteraction`, not a top-level extension like its neighbours
// `assertIsDisplayed` and `assertIsSelected`. Importing it does not resolve.
class BiyuyoShellBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** Set during composition so assertions can inspect the real back stack. */
    private var nav: NavHostController? = null

    /**
     * The `onEntryClick` callback [BiyuyoShell] hands the movements slot, captured so a test
     * can invoke it directly (e.g. to drive a double-tap without depending on a UI node that
     * disappears the moment the first tap navigates away from it).
     */
    private var capturedMovementsOnEntryClick: ((String) -> Unit)? = null

    private val dashboardFakeEntryId = "dash-entry-1"
    private val movementsFakeEntryId = "mov-entry-1"
    private val categoriesFakeCategoryId = "cat-pets"
    private val sourcesFakeSourceId = "src-salary"

    /** Names the create branch the shell routed to, so the two are told apart by what is drawn. */
    private fun creationKindLabel(creationKind: CategoryCreationKind?): String = when (creationKind) {
        is CategoryCreationKind.Root -> "raíz ${creationKind.kind.name}"
        CategoryCreationKind.Nested -> "anidada"
        null -> "sin elección"
    }

    /** Set during composition by the [TransactionsSeeAllRoute] instance so a test can pop it directly. */
    private var capturedSeeAllOnBack: (() -> Unit)? = null

    private fun shell() {
        composeTestRule.setContent {
            BiyuyoTheme {
                val controller = rememberNavController().also { nav = it }
                BiyuyoShell(
                    navController = controller,
                    dashboard = { onEntryClick, onSeeAllTransactions ->
                        Column {
                            BasicText(
                                "panel de inicio",
                                modifier = Modifier.clickable { onEntryClick(dashboardFakeEntryId) },
                            )
                            BasicText(
                                "ver todos",
                                modifier = Modifier.clickable(onClick = onSeeAllTransactions),
                            )
                        }
                    },
                    movements = { onEntryClick, onBack ->
                        if (onBack == null) {
                            capturedMovementsOnEntryClick = onEntryClick
                            BasicText(
                                "lista de movimientos",
                                modifier = Modifier.clickable { onEntryClick(movementsFakeEntryId) },
                            )
                        } else {
                            capturedSeeAllOnBack = onBack
                            BasicText(
                                "todos los movimientos",
                                modifier = Modifier.clickable(onClick = onBack),
                            )
                        }
                    },
                    settings = { BasicText("ajustes") },
                    // A COLUMN, not three stacked texts: the slot's content is
                    // placed straight into the host, where siblings overlap and
                    // the topmost one swallows every tap aimed at the others.
                    categories = { onEditCategory, onCreateCategory ->
                        Column {
                            BasicText(
                                "categorías",
                                modifier = Modifier.clickable { onEditCategory(categoriesFakeCategoryId) },
                            )
                            BasicText(
                                "crear categoría raíz",
                                modifier = Modifier.clickable {
                                    onCreateCategory(CategoryCreationKind.Root(CategoryKind.EXPENSE))
                                },
                            )
                            BasicText(
                                "crear subcategoría",
                                modifier = Modifier.clickable { onCreateCategory(CategoryCreationKind.Nested) },
                            )
                        }
                    },
                    sources = { onAddClick, onEditSource ->
                        Column {
                            BasicText("fuentes", modifier = Modifier.clickable(onClick = onAddClick))
                            BasicText(
                                "editar fuente",
                                modifier = Modifier.clickable { onEditSource(sourcesFakeSourceId) },
                            )
                        }
                    },
                    categoryForm = { categoryId, creationKind, _, onSaved ->
                        BasicText(
                            "formulario ${categoryId ?: creationKindLabel(creationKind)}",
                            modifier = Modifier.clickable(onClick = onSaved),
                        )
                    },
                    // Both exits get their own node so each one can be driven on
                    // its own: a single text wired to both would let a shell that
                    // broke either one pass the test written for the other.
                    sourceForm = { sourceId, onClose, onSaved ->
                        Column {
                            BasicText(
                                "formulario de fuente ${sourceId ?: "nueva"}",
                                modifier = Modifier.clickable(onClick = onSaved),
                            )
                            BasicText("cerrar fuente", modifier = Modifier.clickable(onClick = onClose))
                        }
                    },
                    transactionDetail = { entryId, _, onEdit ->
                        BasicText(
                            "detalle $entryId",
                            modifier = Modifier.clickable { onEdit(entryId) },
                        )
                    },
                    editTransaction = { entryId, _, onSaved ->
                        BasicText(
                            "editar $entryId",
                            modifier = Modifier.clickable(onClick = onSaved),
                        )
                    },
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    /**
     * The dock's own selectable node for a label, not the text inside it. The
     * selection lives on the slot; matching the `BasicText` child would assert
     * against a node that never carries it, and pass whatever the dock does.
     */
    private fun dockSlot(label: String) =
        // Unmerged: the slot's label is a child `BasicText`, and the merged
        // tree folds the two into one node that no longer answers to
        // "selectable with this text inside it".
        composeTestRule.onNode(
            isSelectable() and hasAnyDescendant(hasText(label)),
            useUnmergedTree = true,
        )

    private fun tap(destination: ShellDestination) {
        // The LAST match, not the only one: a slot that lands on the
        // placeholder puts its own name on screen as the title too, so the
        // dock label is no longer unique. The dock is composed after the
        // NavHost inside the shell's Box, so it comes later in traversal
        // order — matching the first node would tap the screen's heading.
        composeTestRule.onAllNodesWithText(destination.label).onLast().performClick()
        composeTestRule.waitForIdle()
    }

    /** Same shape as the existing "switching tabs never grows the back stack" test's own count. */
    private fun backStackDepth(): Int =
        nav!!.currentBackStack.value.mapNotNull { it.destination.route }.size

    /**
     * The dock slots that actually navigate. "Más" is a slot without a route —
     * it opens a sheet over the current screen — so a loop that taps every
     * destination has to skip it or it asserts against a screen that never
     * changed.
     */
    private val routedDestinations get() = shellDestinations.filter { it.route != null }

    /**
     * Movimientos is no longer a dock tab; the Dashboard's "Ver todos" is its
     * entrance. The route stays registered, so the tests that need the list
     * itself go straight to it rather than through a tab that no longer exists.
     */
    private fun openMovementsTab() {
        composeTestRule.runOnUiThread { nav!!.navigate(MovementsRoute) }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `opens on the dashboard`() {
        shell()

        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
    }

    /**
     * Navigating STRAIGHT to the route, not through a dock slot — Movimientos
     * is no longer one. What the dock's own taps do is asserted by the tests
     * below that actually tap it.
     */
    @Test
    fun `navigating to movements swaps the content`() {
        shell()

        openMovementsTab()

        composeTestRule.onNodeWithText("lista de movimientos").assertIsDisplayed()
    }

    @Test
    fun `every destination is reachable from the dock`() {
        shell()

        // Asserted after EACH tap. Checking only the last one lets a slot that
        // never arrived be covered by whatever navigated after it — and the
        // one screen this loop is meant to prove reachable is then whichever
        // happened to be last.
        // Asserted after EACH tap. Checking only the last one would let a slot
        // that never arrived be covered by whatever navigated after it, and
        // the screen this loop proves reachable would be whichever happened to
        // come last.
        //
        for (destination in routedDestinations) {
            tap(destination)

            assertEquals(
                destination,
                nav!!.currentShellDestination(),
                "${destination.label} did not become the current destination",
            )
        }

        // Reportes has no screen yet and so lands on the placeholder — naming
        // itself, which is the whole point of the placeholder carrying a key
        // rather than being generic.
        composeTestRule.onAllNodesWithText(ShellLabels.REPORTS).onLast().assertIsDisplayed()
    }

    @Test
    fun `the dock highlight follows the destination actually shown`() {
        // The bug this guards: a dock tracking its own index instead of the back
        // stack drifts the moment anything else navigates, and the highlight then
        // lies about where you are.
        //
        // The dock's OWN selected state is asserted, not only the route: a dock
        // rendering the wrong slot as current satisfies the route check
        // perfectly, and the highlight is the half the user actually reads.
        shell()

        tap(routedDestinations[2])

        assertEquals(routedDestinations[2], nav!!.currentShellDestination())
        dockSlot(routedDestinations[2].label).assertIsSelected()
        dockSlot(routedDestinations[0].label).assertIsNotSelected()
    }

    @Test
    fun `switching tabs never grows the back stack`() {
        // A tab bar is not a push stack. Measured: after six taps across two
        // tabs the stack holds the graph root, the start destination and the
        // current tab — and nothing more, no matter how many taps.
        //
        // This asserts the OUTCOME rather than naming `launchSingleTop` or
        // `popUpTo`, because an earlier version of this test named one of them
        // and passed with it deleted: the two overlap, so neither is
        // individually falsifiable. Stack depth is.
        shell()

        repeat(3) { tap(routedDestinations[0]) }
        repeat(3) { tap(routedDestinations[1]) }
        repeat(3) { tap(routedDestinations[2]) }

        val destinations = nav!!.currentBackStack.value
            .mapNotNull { it.destination.route }
        assertEquals(2, destinations.size, "back stack grew: $destinations")
    }

    /**
     * Named for what a shell test can actually observe. Whether Compose kept
     * the screen's own state is not visible from here — the dashboard is the
     * graph's START destination and never leaves the stack, so a saved value
     * survives whatever the tab switch does and would prove nothing.
     *
     * What IS observable is that coming back lands on the destination and
     * leaves the stack no deeper than it was: a tab bar that pushed instead of
     * returning would show the same screen and fail this.
     */
    @Test
    fun `returning to a visited destination lands on it without deepening the stack`() {
        shell()
        val depthAtStart = backStackDepth()

        tap(routedDestinations[1])
        tap(routedDestinations[0])

        assertEquals(routedDestinations[0], nav!!.currentShellDestination())
        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
        assertEquals(depthAtStart, backStackDepth(), "returning deepened the stack")
    }

    @Test
    fun `tapping an entry from movements reaches the transaction detail route`() {
        shell()
        openMovementsTab()

        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").assertIsDisplayed()
    }

    @Test
    fun `tapping an entry from dashboard reaches the transaction detail route`() {
        shell()

        composeTestRule.onNodeWithText("panel de inicio").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("detalle $dashboardFakeEntryId").assertIsDisplayed()
    }

    @Test
    fun `the dock stays visible while the detail screen is on top`() {
        // Reversed from the provisional guess — the dock renders
        // unconditionally on every pushed screen in this app's reference set,
        // unlike the AddEntry modal flow that hides it.
        shell()
        openMovementsTab()

        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertIsDisplayed()
        }
    }

    @Test
    fun `tapping an entry pushes the detail route onto the back stack`() {
        shell()
        openMovementsTab()
        val depthBeforeDetail = backStackDepth()

        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthBeforeDetail + 1, backStackDepth(), "detail did not push onto the stack")
    }

    @Test
    fun `tapping the same entry twice leaves the back stack no deeper than a single tap`() {
        // A double-tap must not stack two copies of the same detail entry.
        // Invoked directly through the captured callback rather than a second
        // UI performClick: the UI trigger itself disappears the instant the
        // first tap navigates away from the movements screen, so a literal
        // second tap on it proves nothing — this still exercises the real
        // navigate wiring, only the gesture is skipped.
        shell()
        openMovementsTab()
        val depthBeforeDetail = backStackDepth()
        val onEntryClick = capturedMovementsOnEntryClick!!

        onEntryClick(movementsFakeEntryId)
        onEntryClick(movementsFakeEntryId)
        composeTestRule.waitForIdle()

        assertEquals(
            depthBeforeDetail + 1,
            backStackDepth(),
            "back stack grew from a repeated tap: expected a single push",
        )
    }

    @Test
    fun `tapping edit from the detail screen reaches the edit form`() {
        shell()
        openMovementsTab()
        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("editar $movementsFakeEntryId").assertIsDisplayed()
    }

    @Test
    fun `the edit form is pushed on top of the detail screen`() {
        shell()
        openMovementsTab()
        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()
        val depthAtDetail = backStackDepth()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtDetail + 1, backStackDepth(), "edit form did not push onto the stack")
    }

    @Test
    fun `saving from the edit form returns to the detail screen and not further back`() {
        // The nav-level half: the outcome asserted is the DEPTH the stack lands at, not
        // `popBackStack` having been named somewhere — the same reasoning
        // `switching tabs never grows the back stack` already documents for this file.
        shell()
        openMovementsTab()
        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()
        val depthAtDetail = backStackDepth()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("editar $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtDetail, backStackDepth(), "save did not land back on the detail screen")
        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").assertIsDisplayed()
    }

    @Test
    fun `the dock hides while the edit form is on top`() {
        // Reversed for this ONE destination — the edit form is a
        // dirty-form flow like AddEntry, not a read-only screen like detail.
        shell()
        openMovementsTab()
        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()

        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertDoesNotExist()
        }
    }

    @Test
    fun `the dock still shows on the detail screen unaffected by the edit route hiding it`() {
        // Regression guard: the reversal above touches the dock's visibility on
        // EditTransactionRoute — the detail screen underneath must keep showing it.
        shell()
        openMovementsTab()
        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()
        // This tap IS the save: the fake edit screen wires its own text to the
        // `onSaved` callback the shell hands it, the same way the fake detail
        // screen above wires its text to `onEdit`. So the sequence is
        // detail -> edit -> saved, and what follows is asserted on the detail
        // screen the save popped back to.
        composeTestRule.onNodeWithText("editar $movementsFakeEntryId").performClick()
        composeTestRule.waitForIdle()

        // Asserted explicitly before the dock, so the checks below cannot be
        // satisfied while the edit route — which hides it — is still on top.
        composeTestRule.onNodeWithText("detalle $movementsFakeEntryId").assertIsDisplayed()
        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertIsDisplayed()
        }
    }

    @Test
    fun `tapping Ver todos from the dashboard reaches the full movements list`() {
        shell()

        composeTestRule.onNodeWithText("ver todos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("todos los movimientos").assertIsDisplayed()
    }

    @Test
    fun `the see-all movements screen pushes onto the back stack`() {
        shell()
        val depthBeforeSeeAll = backStackDepth()

        composeTestRule.onNodeWithText("ver todos").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthBeforeSeeAll + 1, backStackDepth(), "see-all did not push onto the stack")
    }

    @Test
    fun `the see-all movements screen's back affordance returns to the dashboard`() {
        shell()

        composeTestRule.onNodeWithText("ver todos").performClick()
        composeTestRule.waitForIdle()
        capturedSeeAllOnBack!!.invoke()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
    }

    @Test
    fun `Movimientos the tab and Ver todos the pushed screen are two different instances`() {
        // The bug this guards: reusing the same route object for both would make the tab and the
        // pushed screen collapse into one back-stack entry instead of two.
        shell()
        openMovementsTab()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("lista de movimientos").assertIsDisplayed()

        // Back to the dashboard by popping rather than by tapping a tab:
        // Movimientos is no longer a dock slot, so this test is about the two
        // ROUTES being distinct, not about how the dock switches between them.
        composeTestRule.runOnUiThread { nav!!.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("ver todos").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("todos los movimientos").assertIsDisplayed()
    }

    @Test
    fun `tapping Mas opens the menu over the current screen`() {
        shell()

        tap(shellDestinations.last())

        composeTestRule.onNodeWithText(MoreMenuLabels.BUDGETS).assertIsDisplayed()
        // The screen underneath is still there — a sheet, not a destination.
        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
    }

    @Test
    fun `tapping a menu tile closes the menu before it navigates`() {
        shell()
        tap(shellDestinations.last())

        composeTestRule.onNodeWithText(MoreMenuLabels.GOALS).performClick()
        composeTestRule.waitForIdle()

        // The tile's own destination is on screen, and the menu is gone rather
        // than left hanging over it: Presupuestos is a sibling tile, so its
        // absence proves the grid itself is no longer composed.
        composeTestRule.onNodeWithText(MoreMenuLabels.BUDGETS, useUnmergedTree = true).assertDoesNotExist()
        assertTrue(
            nav!!.currentBackStackEntry?.destination?.hasRoute(ComingSoonRoute::class) == true,
            "a menu tile did not reach the placeholder",
        )
    }

    @Test
    fun `the menu's Configuracion header link reaches the real settings destination`() {
        // Configuración is the one destination of the nine that has a screen
        // today, so it must NOT land on the placeholder with the other eight.
        // It appears TWICE on purpose — as this header link and as the ninth
        // tile — so both are addressed by position and both are covered.
        shell()
        tap(shellDestinations.last())

        composeTestRule.onAllNodesWithText(MoreMenuLabels.SETTINGS).onFirst().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ajustes").assertIsDisplayed()
    }

    /**
     * Categorías is the second of the nine to grow a real screen, so it has to
     * stop landing on the placeholder the other seven still share.
     *
     * Asserted on the screen's own content, not on the tile's label: the
     * placeholder titles itself with the destination name, so "is Categorías on
     * screen" is true whichever of the two the menu opened.
     */
    @Test
    fun `the menu's Categorias tile reaches the real categories destination`() {
        shell()
        tap(shellDestinations.last())

        composeTestRule.onNodeWithText(MoreMenuLabels.CATEGORIES).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("categorías").assertIsDisplayed()
    }

    @Test
    fun `the menu's Fuentes tile reaches the real income sources destination`() {
        shell()
        tap(shellDestinations.last())

        composeTestRule.onNodeWithText(MoreMenuLabels.INCOME_SOURCES).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("fuentes").assertIsDisplayed()
    }

    /** Opens the categories tab, which the three tests below all start from. */
    private fun openCategoriesTab() {
        tap(shellDestinations.last())
        composeTestRule.onNodeWithText(MoreMenuLabels.CATEGORIES).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `tapping a category reaches its edit form`() {
        shell()
        openCategoriesTab()

        composeTestRule.onNodeWithText("categorías").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("formulario $categoriesFakeCategoryId").assertIsDisplayed()
    }

    /**
     * The two create branches land on DIFFERENT destinations, which is the
     * whole reason the sheet asks: a shell that routed both to one create form
     * would pass a test that only checked "a form opened".
     */
    @Test
    fun `the root and nested create choices reach different forms`() {
        shell()
        openCategoriesTab()

        composeTestRule.onNodeWithText("crear categoría raíz").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("formulario raíz EXPENSE").assertIsDisplayed()

        nav!!.popBackStack()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("crear subcategoría").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("formulario anidada").assertIsDisplayed()
    }

    /**
     * The form is a modal creation flow, not a screen pushed deeper inside a
     * tab, so it joins the edit-transaction route in hiding the dock. Asserted
     * on every slot rather than one: a dock that hid all but one label would
     * pass a single-label check.
     */
    @Test
    fun `the dock hides while a category form is on top`() {
        shell()
        openCategoriesTab()

        composeTestRule.onNodeWithText("categorías").performClick()
        composeTestRule.waitForIdle()

        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertDoesNotExist()
        }
    }

    /** Opens the income sources tab, which the source form tests below all start from. */
    private fun openSourcesTab() {
        tap(shellDestinations.last())
        composeTestRule.onNodeWithText(MoreMenuLabels.INCOME_SOURCES).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `tapping add on the income sources list reaches the create form`() {
        shell()
        openSourcesTab()

        composeTestRule.onNodeWithText("fuentes").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("formulario de fuente nueva").assertIsDisplayed()
    }

    @Test
    fun `tapping an income source reaches the edit form for that same source`() {
        shell()
        openSourcesTab()

        composeTestRule.onNodeWithText("editar fuente").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("formulario de fuente $sourcesFakeSourceId").assertIsDisplayed()
    }

    /**
     * Create and edit are two routes, so each gets its own test: one test
     * covering only the edit form would pass with the create route missing
     * from the dock-hiding check, leaving the dock over a dirty create form.
     */
    @Test
    fun `the dock hides while the source create form is on top`() {
        shell()
        openSourcesTab()

        composeTestRule.onNodeWithText("fuentes").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("formulario de fuente nueva").assertIsDisplayed()
        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertDoesNotExist()
        }
    }

    @Test
    fun `the dock hides while the source edit form is on top`() {
        shell()
        openSourcesTab()

        composeTestRule.onNodeWithText("editar fuente").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("formulario de fuente $sourcesFakeSourceId").assertIsDisplayed()
        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertDoesNotExist()
        }
    }

    /**
     * Save and close are each tested from BOTH forms: create and edit are two
     * routes with their own `composable` blocks, so a single pairing would let
     * one route's broken `onSaved` or `onClose` pass unnoticed.
     */
    @Test
    fun `saving a new source returns to the income sources list`() {
        shell()
        openSourcesTab()
        val depthAtList = backStackDepth()

        composeTestRule.onNodeWithText("fuentes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("formulario de fuente nueva").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtList, backStackDepth(), "save did not land back on the income sources list")
        composeTestRule.onNodeWithText("fuentes").assertIsDisplayed()
    }

    @Test
    fun `closing an edited source returns to the income sources list`() {
        shell()
        openSourcesTab()
        val depthAtList = backStackDepth()

        composeTestRule.onNodeWithText("editar fuente").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("cerrar fuente").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtList, backStackDepth(), "close did not land back on the income sources list")
        composeTestRule.onNodeWithText("fuentes").assertIsDisplayed()
    }

    @Test
    fun `saving an edited source returns to the income sources list`() {
        shell()
        openSourcesTab()
        val depthAtList = backStackDepth()

        composeTestRule.onNodeWithText("editar fuente").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("formulario de fuente $sourcesFakeSourceId").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtList, backStackDepth(), "save did not land back on the income sources list")
        composeTestRule.onNodeWithText("fuentes").assertIsDisplayed()
    }

    @Test
    fun `closing a new source returns to the income sources list`() {
        shell()
        openSourcesTab()
        val depthAtList = backStackDepth()

        composeTestRule.onNodeWithText("fuentes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("cerrar fuente").performClick()
        composeTestRule.waitForIdle()

        assertEquals(depthAtList, backStackDepth(), "close did not land back on the income sources list")
        composeTestRule.onNodeWithText("fuentes").assertIsDisplayed()
    }

    @Test
    fun `the menu's Configuracion tile reaches the real settings destination too`() {
        shell()
        tap(shellDestinations.last())

        composeTestRule.onAllNodesWithText(MoreMenuLabels.SETTINGS).onLast().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ajustes").assertIsDisplayed()
    }

    @Test
    fun `Cuentas and Reportes are told apart even though they share a route class`() {
        // The bug this guards: both are a ComingSoonRoute, so matching the back
        // stack on the route's CLASS reports whichever comes first in the list
        // for both — the dock then highlights Cuentas while Reportes is shown.
        shell()

        tap(routedDestinations[2])

        assertEquals(ShellLabels.REPORTS, nav!!.currentShellDestination()?.label)
    }

    /**
     * The pair in SEQUENCE, which is the case a cold tap on either one cannot
     * catch. They share a destination, so a tab switch that saves and restores
     * state under that destination's id hands the second slot the first one's
     * key — tap Cuentas, then Reportes, and Cuentas is what stays on screen.
     */
    @Test
    fun `going from Cuentas straight to Reportes arrives at Reportes`() {
        shell()

        tap(routedDestinations[1])
        assertEquals(ShellLabels.ACCOUNTS, nav!!.currentShellDestination()?.label)

        tap(routedDestinations[2])

        assertEquals(ShellLabels.REPORTS, nav!!.currentShellDestination()?.label)
        composeTestRule.onAllNodesWithText(ShellLabels.REPORTS).onLast().assertIsDisplayed()
    }

    @Test
    fun `Movimientos is no longer a dock slot`() {
        // Its route stays registered — "Ver todos" is its entrance — but the
        // dock has five slots and Cuentas and Reportes took two of them.
        shell()

        assertTrue(
            shellDestinations.none { it.route == MovementsRoute },
            "Movimientos is still a dock destination",
        )
    }
}
