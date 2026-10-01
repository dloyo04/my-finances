package com.myfinances.ui.amount

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
 * One golden per theme with the field in every state the entry form puts it in,
 * stacked in a single frame so the tints can be compared side by side: empty
 * (placeholder), then a typed amount in the expense, income and transfer colours.
 *
 * The caret is off in every frame. It blinks, so a frame with it on would
 * capture whichever half of the blink the clock happened to be in; its motion
 * has its own test.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AmountEntryFieldScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the empty and typed fields render in each type colour in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame { EveryState() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty and typed fields render in each type colour in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { EveryState() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Composable
    private fun EveryState() {
        val semantic = BiyuyoTheme.semanticColors
        Column(
            modifier = Modifier.width(smallestPhoneViewport.width - BiyuyoTheme.spacing.md * 2),
            verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
        ) {
            AmountEntryField(
                label = "¿Cuánto salió?",
                currencyLabel = "$",
                amountText = "",
                placeholder = "0.00",
                tint = semantic.expense.fg,
                showCaret = false,
                modifier = Modifier.fillMaxWidth(),
            )
            AmountEntryField(
                label = "¿Cuánto salió?",
                currencyLabel = "Bs.",
                amountText = "640.00",
                placeholder = "0.00",
                tint = semantic.expense.fg,
                showCaret = false,
                modifier = Modifier.fillMaxWidth(),
            )
            AmountEntryField(
                label = "¿Cuánto entró?",
                currencyLabel = "$",
                amountText = "1,250.50",
                placeholder = "0.00",
                tint = semantic.income.fg,
                showCaret = false,
                modifier = Modifier.fillMaxWidth(),
            )
            AmountEntryField(
                label = "¿Cuánto vas a mover?",
                currencyLabel = "$",
                amountText = "320",
                placeholder = "0.00",
                tint = semantic.transfer.fg,
                showCaret = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
