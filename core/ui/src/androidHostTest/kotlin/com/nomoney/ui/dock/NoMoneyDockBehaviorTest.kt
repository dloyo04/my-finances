package com.nomoney.ui.dock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The dock is the shell's only persistent navigation surface, so it is a dumb
 * component like every other one in this package: it renders the destinations it
 * is handed and reports taps by index. It resolves no routes and knows no
 * navigation library — that decision belongs to the composition root.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoMoneyDockBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val items = listOf(
        DockItem(label = "Inicio", icon = NoMoneySemanticIcons.income),
        DockItem(label = "Movimientos", icon = NoMoneySemanticIcons.expense),
        DockItem(label = "Ajustes", icon = NoMoneySemanticIcons.adjustment),
    )

    @Test
    fun `renders every destination's label`() {
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 0, onSelect = {}) }
        }

        items.forEach { composeTestRule.onNodeWithContentDescription(it.label).assertIsDisplayed() }
    }

    @Test
    fun `tapping a destination reports its index`() {
        var selected: Int? = null
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 0, onSelect = { selected = it }) }
        }

        composeTestRule.onNodeWithContentDescription("Movimientos").performClick()

        assertEquals(1, selected)
    }

    @Test
    fun `tapping the already selected destination still reports it`() {
        // The shell may want to pop that tab's back stack to its root, which it
        // cannot do if the dock swallows the event as a no-op.
        var selected: Int? = null
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 2, onSelect = { selected = it }) }
        }

        composeTestRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(2, selected)
    }

    @Test
    fun `each destination exposes its label to a screen reader through the icon`() {
        // The glyph is the design's non-color channel. A dock item is a control,
        // not decoration, so its icon carries the label rather than `null` —
        // unlike EntryRow, where adjacent text already announces the row.
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 0, onSelect = {}) }
        }

        items.forEach { composeTestRule.onNodeWithContentDescription(it.label).assertExists() }
    }

    @Test
    fun `an out of range selection renders without marking anything selected`() {
        // Defensive: a shell restoring a stale index after a destination is
        // removed must not crash the only way back to the rest of the app.
        var selected: Int? = null
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 7, onSelect = { selected = it }) }
        }

        composeTestRule.onNodeWithContentDescription("Inicio").assertIsDisplayed()
        assertNull(selected)
    }

    @Test
    fun `an explicit style overrides the ambient tier`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(items = items, selectedIndex = 0, onSelect = {}, style = SolidSurfaceStyle)
            }
        }

        composeTestRule.onNodeWithContentDescription("Inicio").assertIsDisplayed()
    }

    @Test
    fun `renders a provided center slot's content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = {},
                    center = { BasicText(text = "FAB") },
                )
            }
        }

        composeTestRule.onNodeWithText("FAB").assertIsDisplayed()
    }

    @Test
    fun `renders no center slot when none is provided`() {
        composeTestRule.setContent {
            NoMoneyTheme { NoMoneyDock(items = items, selectedIndex = 0, onSelect = {}) }
        }

        composeTestRule.onNodeWithText("FAB", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a center slot does not shift destination indices`() {
        // The slot is not a DockItem, so it must never consume an index —
        // the destination after it still reports its own original position.
        var selected: Int? = null
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = { selected = it },
                    center = { BasicText(text = "FAB") },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(2, selected)
    }

    @Test
    fun `tapping the center slot's own content never reports a destination index`() {
        var selected: Int? = null
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = { selected = it },
                    center = { BasicText(text = "FAB") },
                )
            }
        }

        composeTestRule.onNodeWithText("FAB").performClick()

        assertNull(selected)
    }

    @Test
    fun `scrub from center changes no route before release and never registers`() {
        val four = items + DockItem("Más", NoMoneySemanticIcons.adjustment)
        val selections = mutableListOf<Int>()
        var registrations = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(four, selectedIndex = 0, onSelect = { selections += it }, center = {
                    DockMatrixAction("Registrar", onClick = { registrations++ })
                })
            }
        }
        val start = composeTestRule.onNodeWithContentDescription("Registrar").fetchSemanticsNode().boundsInRoot.center
        val end = composeTestRule.onNodeWithContentDescription("Más").fetchSemanticsNode().boundsInRoot.center
        composeTestRule.onRoot().performTouchInput { down(start); moveTo(end) }
        composeTestRule.runOnIdle { assertEquals(emptyList(), selections); assertEquals(0, registrations) }
        composeTestRule.onRoot().performTouchInput { up() }
        composeTestRule.runOnIdle { assertEquals(listOf(3), selections); assertEquals(0, registrations) }
        composeTestRule.onNodeWithContentDescription("Registrar").performClick()
        composeTestRule.runOnIdle { assertEquals(1, registrations); assertEquals(listOf(3), selections) }
    }

    @Test
    fun `cancelled drag and vertical center movement never navigate or register`() {
        val four = items + DockItem("Más", NoMoneySemanticIcons.adjustment)
        val selections = mutableListOf<Int>()
        var registrations = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyDock(four, selectedIndex = 0, onSelect = { selections += it }, center = {
                    DockMatrixAction("Registrar", onClick = { registrations++ })
                })
            }
        }
        val first = composeTestRule.onNodeWithContentDescription("Inicio").fetchSemanticsNode().boundsInRoot.center
        val last = composeTestRule.onNodeWithContentDescription("Más").fetchSemanticsNode().boundsInRoot.center
        composeTestRule.onRoot().performTouchInput { down(first); moveTo(last); cancel() }
        val fab = composeTestRule.onNodeWithContentDescription("Registrar").fetchSemanticsNode().boundsInRoot
        composeTestRule.onRoot().performTouchInput { down(fab.center); moveTo(fab.center + Offset(0f, fab.height * 0.4f)); up() }
        composeTestRule.runOnIdle { assertEquals(emptyList(), selections); assertEquals(0, registrations) }
    }

    @Test
    fun `rtl scrub follows physical destination without shifting logical index`() {
        val four = items + DockItem("Más", NoMoneySemanticIcons.adjustment)
        val selections = mutableListOf<Int>()
        composeTestRule.setContent {
            NoMoneyTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NoMoneyDock(four, selectedIndex = 0, onSelect = { selections += it }, center = {
                        DockMatrixAction("Registrar", onClick = {})
                    })
                }
            }
        }
        val first = composeTestRule.onNodeWithContentDescription("Inicio").fetchSemanticsNode().boundsInRoot.center
        val third = composeTestRule.onNodeWithContentDescription("Ajustes").fetchSemanticsNode().boundsInRoot.center
        composeTestRule.onRoot().performTouchInput { down(first); moveTo(third); up() }
        composeTestRule.runOnIdle { assertEquals(listOf(2), selections) }
    }
}
