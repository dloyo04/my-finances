package com.nomoney.ui.chip

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Content and interaction only. The dashed outline and the tint are proven by
 * [AddChipScreenshotTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AddChipBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the add chip reads as a plus before its label`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                AddChip(label = "Etiqueta", tint = NoMoneyTheme.semanticColors.expense.fg, onClick = {})
            }
        }

        composeTestRule.onNodeWithText("+ Etiqueta").assertIsDisplayed()
    }

    @Test
    fun `tapping the add chip invokes onClick once`() {
        var taps = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                AddChip(label = "Etiqueta", tint = NoMoneyTheme.semanticColors.income.fg, onClick = { taps++ })
            }
        }

        composeTestRule.onNodeWithText("+ Etiqueta").performClick()

        assertEquals(1, taps)
    }

    @Test
    fun `the add chip shows whatever label it is given`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                AddChip(label = "Tag", tint = NoMoneyTheme.semanticColors.transfer.fg, onClick = {})
            }
        }

        composeTestRule.onNodeWithText("+ Tag").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ Etiqueta").assertDoesNotExist()
    }

    /**
     * A tag chip is the kit's existing [Chip]: tapping it is how a tag is taken
     * off, so the remove callback has to arrive carrying that chip's own tag
     * and no other. The chips sit next to an add chip, as on the form.
     */
    @Test
    fun `tapping one tag chip reports only that tag for removal`() {
        val removed = mutableListOf<String>()
        composeTestRule.setContent {
            NoMoneyTheme {
                Row {
                    listOf("esencial", "mercado").forEach { tag ->
                        Chip(label = "#$tag", onClick = { removed += tag })
                    }
                    AddChip(label = "Etiqueta", tint = NoMoneyTheme.semanticColors.expense.fg, onClick = {})
                }
            }
        }

        composeTestRule.onNodeWithText("#mercado").performClick()

        assertEquals(listOf("mercado"), removed)
    }
}
