package com.myfinances.ui.swipe

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val archiveLabel = "Archivar"
private const val rowText = "Mercantil"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SwipeToRevealRowBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setRow(onAction: () -> Unit = {}) {
        composeTestRule.setContent {
            BiyuyoTheme {
                SwipeToRevealRow(
                    actionLabel = archiveLabel,
                    actionIcon = BiyuyoSemanticIcons.destructive,
                    actionTint = BiyuyoTheme.semanticColors.destructive.fg,
                    onAction = onAction,
                ) {
                    BasicText(rowText)
                }
            }
        }
    }

    @Test
    fun `the action is reachable without the drag gesture at all`() {
        // The point of the whole component. A drag is invisible — nothing on
        // screen says it is available — and unusable by switch or screen
        // reader. If this is the only way to archive an account, then for some
        // users the account cannot be archived. Deleting the custom action
        // leaves the row looking and dragging exactly the same, and only this
        // test notices.
        var archived = false
        setRow(onAction = { archived = true })

        val node = composeTestRule.onNodeWithText(rowText).fetchSemanticsNode()
        val action = node.config.getOrNull(SemanticsActions.CustomActions)
            ?.firstOrNull { it.label == archiveLabel }
        assertNotNull(action, "the row published no accessibility action named $archiveLabel")
        composeTestRule.runOnUiThread { action.action() }

        assertTrue(archived, "the published accessibility action did nothing")
    }

    @Test
    fun `the custom action is labelled with what it does`() {
        // "Archivar", not "Acción" — the label is what a screen reader reads
        // out, so a generic one tells the user nothing about what will happen.
        setRow()

        val labels = composeTestRule.onNodeWithText(rowText).fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
            .map { it.label }

        assertEquals(listOf(archiveLabel), labels)
    }

    @Test
    fun `tapping the revealed action reports it`() {
        var archived = false
        setRow(onAction = { archived = true })

        composeTestRule.onNodeWithText(archiveLabel).performClick()

        assertEquals(true, archived)
    }

    @Test
    fun `the row's own content still renders`() {
        setRow()

        composeTestRule.onNodeWithText(rowText).assertIsDisplayed()
    }
}
