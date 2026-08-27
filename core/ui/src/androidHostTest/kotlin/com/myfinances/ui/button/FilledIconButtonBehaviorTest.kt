package com.myfinances.ui.button

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Plus
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilledIconButtonBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val description = "Nueva categoría"

    @Test
    fun `tapping the button fires its action`() {
        var taps = 0
        composeTestRule.setContent {
            BiyuyoTheme {
                FilledIconButton(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = description,
                    onClick = { taps++ },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(description).performClick()

        assertEquals(1, taps)
    }

    /**
     * The circle is drawn smaller than the guideline on purpose, so the target
     * has to be measured rather than assumed. Asserted on the node the user
     * actually touches — a test that measured the drawn circle would report 40
     * and call it a pass.
     *
     * The literal 48 is spelled out rather than read from the token: a test that
     * compared the token against itself would hold at any value, including one
     * somebody lowered to make a layout fit.
     */
    @Test
    fun `the touch target meets the guideline even though the circle is smaller`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                FilledIconButton(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = description,
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription(description)
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }
}
