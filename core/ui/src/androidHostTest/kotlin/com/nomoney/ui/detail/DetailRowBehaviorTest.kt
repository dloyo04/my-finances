package com.nomoney.ui.detail

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Content/behavior only — no pixels. The icon-tile size, text sizes and
 * divider paint are proven by [DetailRowScreenshotTest] instead. The caller
 * formats [DetailRow]'s `value` string (EntryRow/AmountDisplay precedent), so
 * this file never exercises money formatting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DetailRowBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `renders the label and value`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal")
            }
        }

        composeTestRule.onNodeWithText("Cuenta").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banco Principal").assertIsDisplayed()
    }

    @Test
    fun `a null leading renders no leading content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal", leading = null)
            }
        }

        composeTestRule.onNodeWithText("icono-cuenta").assertDoesNotExist()
    }

    @Test
    fun `a non-null leading renders its content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(
                    label = "Cuenta",
                    value = "Banco Principal",
                    leading = { BasicText(text = "icono-cuenta") },
                )
            }
        }

        composeTestRule.onNodeWithText("icono-cuenta").assertIsDisplayed()
    }

    @Test
    fun `a null trailing renders no trailing content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(label = "Categoría", value = "Comida", trailing = null)
            }
        }

        composeTestRule.onNodeWithText("50%").assertDoesNotExist()
    }

    @Test
    fun `a non-null trailing renders its content`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(
                    label = "Categoría",
                    value = "Comida",
                    trailing = { BasicText(text = "50%") },
                )
            }
        }

        composeTestRule.onNodeWithText("50%").assertIsDisplayed()
    }

    @Test
    fun `a null onClick renders a non-clickable row with no caret`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal", onClick = null)
            }
        }

        composeTestRule.onNodeWithText("Cuenta").assertHasNoClickAction()
        composeTestRule.onNodeWithTag(detailRowCaretTestTag).assertDoesNotExist()
    }

    // No `.onParent()` here: `clickable()` merges the row's descendant
    // semantics (both label and value text) into the clickable node's own
    // config, so `onNodeWithText` already resolves directly to the row
    // itself once `onClick` is non-null — the same merged-node shape
    // `EntryRowBehaviorTest`'s equivalent tests rely on. The caret's own
    // test tag is a non-mergeable property, so it disappears from the
    // default merged tree once the row absorbs it — `useUnmergedTree` reads
    // the caret's own node directly instead, the documented escape hatch
    // for exactly this shape.
    @Test
    fun `a non-null onClick renders a clickable row with a caret`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(label = "Cuenta", value = "Banco Principal", onClick = {})
            }
        }

        composeTestRule.onNodeWithText("Cuenta").assertHasClickAction()
        composeTestRule.onNodeWithTag(detailRowCaretTestTag, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `tapping a clickable row invokes onClick`() {
        var clicked = false
        composeTestRule.setContent {
            NoMoneyTheme {
                DetailRow(
                    label = "Cuenta",
                    value = "Banco Principal",
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Cuenta").performClick()

        assertTrue(clicked)
    }
}
