package com.myfinances.ui.modal

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.TreeStructure
import com.myfinances.designsystem.BiyuyoTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SheetOptionRowBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val title = "Categoría raíz"
    private val description = "Una categoría de primer nivel"

    @Composable
    private fun Row(onClick: () -> Unit) {
        BiyuyoTheme {
            SheetOptionRow(
                icon = PhosphorIcons.Regular.TreeStructure,
                title = title,
                description = description,
                trailingIcon = PhosphorIcons.Regular.CaretRight,
                onClick = onClick,
            )
        }
    }

    /**
     * The row is announced as ONE node carrying both lines. Found by the merged
     * description rather than by the title, because finding it by title would
     * pass just as well if the row had stayed four separate nodes — which is
     * the thing this asserts against.
     */
    @Test
    fun `the row is announced as a single choice carrying both lines`() {
        composeTestRule.setContent { Row(onClick = {}) }

        composeTestRule
            .onNodeWithContentDescription("$title. $description")
            .assertIsDisplayed()
    }

    /**
     * Clicking through the merged node is what a screen reader and a thumb both
     * do — the whole row, not the caret. A test that clicked the caret would
     * prove nothing about the row being the target.
     */
    @Test
    fun `tapping the row fires its action`() {
        var taps = 0
        composeTestRule.setContent { Row(onClick = { taps++ }) }

        composeTestRule.onNodeWithContentDescription("$title. $description").performClick()

        assertEquals(1, taps)
    }

    /**
     * Merging must not swallow the copy: the description is what separates one
     * option from another, and a merged node that dropped it would still be
     * clickable and still be announced.
     */
    @Test
    fun `the description is rendered and not merely announced`() {
        composeTestRule.setContent { Row(onClick = {}) }

        composeTestRule.onNodeWithText(description, useUnmergedTree = true).assertIsDisplayed()
    }
}
