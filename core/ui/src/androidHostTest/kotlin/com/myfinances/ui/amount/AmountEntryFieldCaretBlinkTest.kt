package com.myfinances.ui.amount

import androidx.compose.animation.core.TweenSpec
import androidx.compose.runtime.State
import androidx.compose.ui.test.junit4.createComposeRule
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.motion.biyuyoMotion
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The caret is the one moving part of the field, and a caret that never moved
 * would look exactly like a correct one in every golden, so its motion gets its
 * own test. It reads the strength the caret is painted with, with the test
 * clock held still between samples, across one full blink.
 *
 * The strength is read from state rather than from pixels: a capture waits for
 * the window to go idle, and a window with an endless animation in it never does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AmountEntryFieldCaretBlinkTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val halfBlinkMillis = (biyuyoMotion.caretBlink.animation as TweenSpec<Float>).durationMillis.toLong()

    @Test
    fun `the caret fades out over half a blink and back in over the next half`() {
        composeTestRule.mainClock.autoAdvance = false
        lateinit var caretAlpha: State<Float>
        composeTestRule.setContent {
            BiyuyoTheme {
                caretAlpha = rememberCaretAlpha()
            }
        }

        composeTestRule.mainClock.advanceTimeByFrame()
        val start = caretAlpha.value
        composeTestRule.mainClock.advanceTimeBy(halfBlinkMillis)
        val halfway = caretAlpha.value
        composeTestRule.mainClock.advanceTimeBy(halfBlinkMillis)
        val end = caretAlpha.value

        assertTrue(start - halfway > FADE_MARGIN, "the caret must fade out: $start then $halfway")
        assertTrue(end - halfway > FADE_MARGIN, "the caret must fade back in: $halfway then $end")
    }

    @Test
    fun `the caret never paints stronger than its peak`() {
        composeTestRule.mainClock.autoAdvance = false
        lateinit var caretAlpha: State<Float>
        composeTestRule.setContent {
            BiyuyoTheme {
                caretAlpha = rememberCaretAlpha()
            }
        }

        val samples = (0 until 8).map {
            composeTestRule.mainClock.advanceTimeBy(halfBlinkMillis / 4)
            caretAlpha.value
        }

        assertTrue(samples.all { it in 0f..AMOUNT_ENTRY_CARET_PEAK_ALPHA }, "samples left the 0 to peak range: $samples")
    }

    private companion object {
        const val FADE_MARGIN = 0.3f
    }
}
