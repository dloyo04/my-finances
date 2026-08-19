package com.myfinances.ui.mascot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ALL TWELVE in one frame, which is the only capture that can do the job here.
 * Every emote shares one body and differs by a few strokes; a golden per emote
 * would show twelve nearly identical pigs and prove nothing about whether any
 * two are actually distinguishable. Side by side, a face that failed to draw —
 * or drew as its neighbour — is immediate.
 *
 * Sized so all twelve fit INSIDE the frame. A larger, more legible grid ran
 * past the bottom and captured eight, which would have left a golden whose own
 * name promised twelve — the failure the frame was introduced to stop.
 */
@Composable
private fun EveryEmote() {
    FlowRow(
        modifier = Modifier.padding(BiyuyoTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.xs),
        maxItemsInEachRow = 4,
    ) {
        BiyuyoEmote.entries.forEach { emote ->
            BiyuyoMascot(emote = emote, contentDescription = emote.name, size = 74.dp)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoMascotScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all twelve expressions render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { Column { EveryEmote() } }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `all twelve expressions keep their own colours on a dark ground`() {
        // He is brand artwork: his body stays the same near-white in dark mode,
        // exactly as a logo would. This capture is what would catch someone
        // "helpfully" resolving him through the theme.
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { Column { EveryEmote() } }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
