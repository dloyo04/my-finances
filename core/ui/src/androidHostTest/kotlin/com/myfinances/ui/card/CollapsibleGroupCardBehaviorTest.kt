package com.myfinances.ui.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CollapsibleGroupCardBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun Card(
        expanded: Boolean,
        onHeaderClick: () -> Unit = {},
        onActionClick: () -> Unit = {},
    ) {
        BiyuyoTheme {
            CollapsibleGroupCard(
                expanded = expanded,
                onHeaderClick = onHeaderClick,
                header = {
                    Row(modifier = Modifier.padding(BiyuyoTheme.spacing.md)) {
                        BasicText(text = "Alimentación")
                        BasicText(
                            text = "Archivar",
                            modifier = Modifier.clickable(onClick = onActionClick),
                        )
                    }
                },
            ) {
                BasicText(
                    text = "Supermercado",
                    modifier = Modifier.padding(BiyuyoTheme.spacing.md),
                )
            }
        }
    }

    @Test
    fun `an expanded card shows its children`() {
        composeTestRule.setContent { Card(expanded = true) }

        composeTestRule.onNodeWithText("Supermercado").assertIsDisplayed()
    }

    /**
     * [assertIsNotDisplayed] rather than [androidx.compose.ui.test.assertDoesNotExist]:
     * a collapsed body that still occupies its space would fail this and pass
     * an existence check inverted, and "collapsed" means the user cannot see it,
     * not that the node was destroyed.
     */
    @Test
    fun `a collapsed card hides its children`() {
        composeTestRule.setContent { Card(expanded = false) }

        composeTestRule.onNodeWithText("Alimentación").assertIsDisplayed()
        composeTestRule.onNodeWithText("Supermercado").assertIsNotDisplayed()
    }

    @Test
    fun `tapping the header toggles the card`() {
        var toggles = 0
        composeTestRule.setContent { Card(expanded = false, onHeaderClick = { toggles++ }) }

        composeTestRule.onNodeWithText("Alimentación").performClick()

        assertEquals(1, toggles)
    }

    /**
     * The toggle belongs to the HEADER, not to the card, so a tap on a child row
     * opens that child rather than closing the group under the user's finger.
     *
     * This replaced a test that tapped a trailing action in the header and
     * asserted the card did not toggle. That one could not fail: an inner
     * clickable consumes the tap whatever this component does with its own, so
     * the assertion held even with the toggle moved onto the entire card. The
     * body is the part only this component's own scoping decides.
     */
    @Test
    fun `tapping a child row does not toggle the card`() {
        var toggles = 0
        composeTestRule.setContent { Card(expanded = true, onHeaderClick = { toggles++ }) }

        composeTestRule.onNodeWithText("Supermercado").performClick()

        assertEquals(0, toggles)
    }
}
