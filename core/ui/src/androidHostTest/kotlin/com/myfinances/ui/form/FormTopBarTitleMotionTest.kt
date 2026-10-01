package com.myfinances.ui.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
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

/**
 * A title that changes because the user did something (the entry form retitles itself when the
 * type is switched) fades from the old text to the new one instead of swapping. Observed with the
 * test clock held still: partway through the change both titles are on screen, and once it has
 * settled only the new one is. A snap would leave only the new one at every sample.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormTopBarTitleMotionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var title by mutableStateOf("Salió biyuyo")

    private fun setBar() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BiyuyoTheme {
                FormTopBar(title = title, onClose = {}, closeContentDescription = "Cerrar")
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    /** The write is flushed by hand because the automatic flush rides on the clock that is held still. */
    private fun retitle(newTitle: String) {
        title = newTitle
        Snapshot.sendApplyNotifications()
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `both titles are on screen partway through a change`() {
        setBar()

        retitle("Entró biyuyo")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick / 2L)

        composeTestRule.onNodeWithText("Salió biyuyo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Entró biyuyo").assertIsDisplayed()
    }

    @Test
    fun `only the new title remains once the change has settled`() {
        setBar()

        retitle("Entró biyuyo")
        composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.standard * 2L)

        composeTestRule.onNodeWithText("Salió biyuyo").assertDoesNotExist()
        composeTestRule.onNodeWithText("Entró biyuyo").assertIsDisplayed()
    }
}
