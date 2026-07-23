package com.myfinances.ui.toggle

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Content/behavior only — no pixels. The active-vs-inactive thumb fill
 * difference is proven by [SegmentedToggleScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SegmentedToggleBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val options = listOf("Ingreso", "Gasto", "Transferencia")

    @Test
    fun `renders every option label`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                SegmentedToggle(options = options, selectedIndex = 0, onSelect = {})
            }
        }

        options.forEach { option ->
            composeTestRule.onNodeWithText(option).assertExists()
        }
    }

    @Test
    fun `tapping an option invokes onSelect with its index`() {
        var selected = -1
        composeTestRule.setContent {
            BiyuyoTheme {
                SegmentedToggle(options = options, selectedIndex = 0, onSelect = { selected = it })
            }
        }

        composeTestRule.onNodeWithText("Transferencia").performClick()

        assertEquals(2, selected)
    }

    @Test
    fun `an explicit style and tint still render every option`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                SegmentedToggle(
                    options = options,
                    selectedIndex = 1,
                    onSelect = {},
                    tint = BiyuyoTheme.colors.outline,
                    style = SolidSurfaceStyle,
                )
            }
        }

        options.forEach { option ->
            composeTestRule.onNodeWithText(option).assertExists()
        }
    }
}
