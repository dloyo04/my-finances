package com.myfinances.ui.toggle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import com.myfinances.designsystem.motion.biyuyoMotion
import com.myfinances.ui.color.onColorFor
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * A segment that becomes selected fades its thumb in and eases its label to the
 * selected colour instead of snapping. The values are read from the state the
 * segment paints with, sampled with the test clock held still: before the change,
 * partway through it, and once it has settled. A snap would make the middle
 * sample equal the last.
 *
 * They are read from state rather than from pixels because a frame capture
 * waits for the clock to go idle, so it cannot be taken mid-animation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SegmentedToggleMotionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val fill = lightBiyuyoSemanticColors.expense.fg
    private val inactiveContent = lightBiyuyoColors.onSurfaceVariant

    private lateinit var paint: SegmentPaint
    private var active by mutableStateOf(false)

    private fun setSegment() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                paint = rememberSegmentPaint(active = active, fill = fill, inactiveContent = inactiveContent)
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    /**
     * The state write is flushed by hand because the clock is held still: the
     * automatic flush rides on the same clock, so without it the change would
     * never reach the composition.
     */
    private fun select() {
        active = true
        Snapshot.sendApplyNotifications()
        composeTestRule.mainClock.advanceTimeByFrame()
    }

    private fun advanceHalfQuick() = composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick / 2L)

    private fun advancePastQuick() = composeTestRule.mainClock.advanceTimeBy(biyuyoMotion.quick.toLong())

    @Test
    fun `an unselected segment has no thumb and a muted label`() {
        setSegment()

        assertEquals(0f, paint.thumbAlpha.value)
        assertEquals(inactiveContent, paint.content.value)
    }

    @Test
    fun `the thumb fades in over the quick duration rather than snapping`() {
        setSegment()
        val before = paint.thumbAlpha.value

        select()
        advanceHalfQuick()
        val partway = paint.thumbAlpha.value
        advancePastQuick()
        val settled = paint.thumbAlpha.value

        assertNotEquals(before, partway, "the thumb had not started to fade in halfway through")
        assertNotEquals(settled, partway, "the thumb snapped to full strength instead of fading")
        assertEquals(1f, settled)
    }

    @Test
    fun `the label eases to the colour that reads on the thumb`() {
        setSegment()

        select()
        advanceHalfQuick()
        val partway: Color = paint.content.value
        advancePastQuick()
        val settled: Color = paint.content.value

        assertNotEquals(inactiveContent, partway, "the label had not started to change halfway through")
        assertNotEquals(settled, partway, "the label snapped to its final colour instead of easing")
        assertEquals(onColorFor(fill), settled)
    }
}
