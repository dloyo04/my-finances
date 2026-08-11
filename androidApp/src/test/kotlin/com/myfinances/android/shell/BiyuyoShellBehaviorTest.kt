package com.myfinances.android.shell

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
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

    private fun shell() {
        composeTestRule.setContent {
            BiyuyoTheme {
                val controller = rememberNavController().also { nav = it }
                BiyuyoShell(
                    navController = controller,
                    dashboard = { onEntryClick ->
                        BasicText(
                            "panel de inicio",
                            modifier = Modifier.clickable { onEntryClick(dashboardFakeEntryId) },
                        )
                    },
                    movements = { onEntryClick ->
                        capturedMovementsOnEntryClick = onEntryClick
                        BasicText(
                            "lista de movimientos",
                            modifier = Modifier.clickable { onEntryClick(movementsFakeEntryId) },
                        )
                    },
                    settings = { BasicText("ajustes") },
                    transactionDetail = { entryId, _ -> BasicText("detalle $entryId") },
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun tap(destination: ShellDestination) {
        composeTestRule.onNodeWithText(destination.label).performClick()
        composeTestRule.waitForIdle()
    }

    /** Same shape as the existing "switching tabs never grows the back stack" test's own count. */
    private fun backStackDepth(): Int =
        nav!!.currentBackStack.value.mapNotNull { it.destination.route }.size

    @Test
    fun `opens on the dashboard`() {
        shell()

        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
    }

    @Test
    fun `tapping a dock destination swaps the content`() {
        shell()

        tap(shellDestinations[1])

        composeTestRule.onNodeWithText("lista de movimientos").assertIsDisplayed()
    }

    @Test
    fun `every destination is reachable from the dock`() {
        shell()

        for (destination in shellDestinations) {
            tap(destination)
        }

        composeTestRule.onNodeWithText("ajustes").assertIsDisplayed()
    }

    @Test
    fun `the dock highlight follows the destination actually shown`() {
        // The bug this guards: a dock tracking its own index instead of the back
        // stack drifts the moment anything else navigates, and the highlight then
        // lies about where you are.
        shell()

        tap(shellDestinations[2])

        assertEquals(shellDestinations[2], nav!!.currentShellDestination())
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

        repeat(3) { tap(shellDestinations[0]) }
        repeat(3) { tap(shellDestinations[1]) }
        repeat(3) { tap(shellDestinations[2]) }

        val destinations = nav!!.currentBackStack.value
            .mapNotNull { it.destination.route }
        assertEquals(2, destinations.size, "back stack grew: $destinations")
    }

    @Test
    fun `returning to a visited destination restores it rather than rebuilding the stack`() {
        shell()

        tap(shellDestinations[1])
        tap(shellDestinations[0])

        assertEquals(shellDestinations[0], nav!!.currentShellDestination())
        composeTestRule.onNodeWithText("panel de inicio").assertIsDisplayed()
    }

    @Test
    fun `tapping an entry from movements reaches the transaction detail route`() {
        shell()
        tap(shellDestinations[1])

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
        // D7: reversed from the provisional guess — the dock renders
        // unconditionally on every pushed screen in this app's reference set,
        // unlike the AddEntry modal flow that hides it.
        shell()
        tap(shellDestinations[1])

        composeTestRule.onNodeWithText("lista de movimientos").performClick()
        composeTestRule.waitForIdle()

        for (destination in shellDestinations) {
            composeTestRule.onNodeWithText(destination.label).assertIsDisplayed()
        }
    }

    @Test
    fun `tapping an entry pushes the detail route onto the back stack`() {
        shell()
        tap(shellDestinations[1])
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
        tap(shellDestinations[1])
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
}
