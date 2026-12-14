package com.nomoney.ui.mascot

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoMoneyMascotBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the mascot announces what the caller says he means`() {
        // He is never decoration in this product: every use is the subject of
        // an empty state, a celebration or a failure. A canvas with no
        // description is silent to a screen reader, so the parameter has no
        // default and this is what proves it reaches the tree.
        composeTestRule.setContent {
            NoMoneyTheme {
                NoMoneyMascot(
                    emote = NoMoneyEmote.Curious,
                    contentDescription = "Todavía no hay movimientos",
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Todavía no hay movimientos").assertIsDisplayed()
    }

    @Test
    fun `every expression the enum names actually renders`() {
        // Guards the `when` in the drawing code: Kotlin makes it exhaustive, so
        // a new emote cannot be forgotten — but a branch left as `Unit` while
        // its face is still unwritten would compile and draw a blank pig.
        // Rendering all twelve at once fails on the first one that throws.
        composeTestRule.setContent {
            NoMoneyTheme {
                // Small enough that all twelve fit on one screen. At their
                // default size the column runs well past the viewport and the
                // ones below the fold are not displayed — so the assertion
                // would be checking the frame, not the drawing.
                androidx.compose.foundation.layout.Column {
                    NoMoneyEmote.entries.forEach {
                        NoMoneyMascot(emote = it, contentDescription = it.name, size = 24.dp)
                    }
                }
            }
        }

        for (emote in NoMoneyEmote.entries) {
            composeTestRule.onNodeWithContentDescription(emote.name).assertIsDisplayed()
        }
    }

    @Test
    fun `the set covers the twelve reactions the brand reference defines`() {
        // Pinned against the reference rather than left open-ended: the emote
        // sheet pairs each face with a trigger in the product, so silently
        // dropping one would leave a screen with nothing to show.
        assertEquals(12, NoMoneyEmote.entries.size)
    }
}
