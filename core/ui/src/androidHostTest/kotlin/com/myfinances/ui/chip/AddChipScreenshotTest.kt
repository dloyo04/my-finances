package com.myfinances.ui.chip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.smallestPhoneViewport
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The add chip in each type colour, each row ending where the form's tag row
 * does: two tag chips, then the add chip. The tag chips are the unselected
 * [Chip], so the filled pill and the dashed one are compared in the same frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AddChipScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the dashed add chip sits beside tag chips in each type colour in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame { TagRows() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the dashed add chip sits beside tag chips in each type colour in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { TagRows() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Composable
    private fun TagRows() {
        val semantic = BiyuyoTheme.semanticColors
        Column(
            modifier = Modifier.width(smallestPhoneViewport.width - BiyuyoTheme.spacing.md * 2),
            verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md),
        ) {
            listOf(semantic.income.fg, semantic.expense.fg, semantic.transfer.fg).forEach { tint ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Chip(label = "#esencial", onClick = {})
                    Chip(label = "#mercado", onClick = {})
                    AddChip(label = "Etiqueta", tint = tint, onClick = {})
                }
            }
        }
    }
}
