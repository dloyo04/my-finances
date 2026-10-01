package com.myfinances.ui.amount

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.motion.biyuyoMotion
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The prompt above the amount changes when the user switches the entry type ("¿Cuánto salió?" to
 * "¿Cuánto entró?"), so it fades between the two instead of swapping. Observed with the test clock
 * held still: partway through, both prompts are on screen; once settled, only the new one. The
 * figure itself never goes through this change, so it stays put while the words move.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AmountEntryFieldPromptMotionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var label by mutableStateOf("¿Cuánto salió?")

    private fun setField() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BiyuyoTheme {
                AmountEntryField(
                    label = label,
                    currencyLabel = "$",
                    amountText = "25",
                    placeholder = "0.00",
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                    showCaret = false,
                    // Full width, as the entry form lays it out, so the centred prompt has room
                    // to show any sideways drift.
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    /** The write is flushed by hand because the automatic flush rides on the clock that is held still. */
    private fun relabel(newLabel: String) {
        label = newLabel
        Snapshot.sendApplyNotifications()
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `both prompts are on screen partway through a change`() {
        setField()

        relabel("¿Cuánto entró?")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick / 2L)

        composeTestRule.onNodeWithText("¿Cuánto salió?").assertIsDisplayed()
        composeTestRule.onNodeWithText("¿Cuánto entró?").assertIsDisplayed()
    }

    @Test
    fun `only the new prompt remains once the change has settled`() {
        setField()

        relabel("¿Cuánto entró?")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.standard * 2L)

        composeTestRule.onNodeWithText("¿Cuánto salió?").assertDoesNotExist()
        composeTestRule.onNodeWithText("¿Cuánto entró?").assertIsDisplayed()
    }

    /**
     * The column centres the prompt, and the two wordings differ in width. While both are on
     * screen the transition box is as wide as the longer one, so a shorter prompt pinned to one
     * edge of it would jump sideways the moment the box shrinks to its own width.
     */
    @Test
    fun `a shorter prompt stays centred from partway through the change to its end`() {
        label = "¿Cuánto vas a mover?"
        setField()

        relabel("¿Cuánto salió?")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick / 2L)
        val centreMidway = promptCentreX("¿Cuánto salió?")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.standard * 2L)
        val centreSettled = promptCentreX("¿Cuánto salió?")

        assertEquals(centreSettled, centreMidway, absoluteTolerance = 1f)
    }

    private fun promptCentreX(text: String): Float =
        composeTestRule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.x

    @Test
    fun `the figure is untouched while the prompt changes`() {
        setField()

        relabel("¿Cuánto entró?")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick / 2L)

        composeTestRule.onNodeWithText("25").assertIsDisplayed()
    }
}
