package com.myfinances.ui.toggle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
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

    private val iconOptions = listOf(
        SegmentedOption(label = "Ingreso", icon = BiyuyoSemanticIcons.income),
        SegmentedOption(label = "Gasto", icon = BiyuyoSemanticIcons.expense),
        SegmentedOption(label = "Transferir", icon = BiyuyoSemanticIcons.transfer),
    )

    /**
     * Selection lives in the caller, so these tests host a real state holder:
     * a toggle that ignored its own `enabled` flag would then visibly move the
     * selection, instead of merely forgetting to call a lambda.
     */
    private fun setIconToggle(initialIndex: Int, enabled: Boolean, calls: MutableList<Int>) {
        composeTestRule.setContent {
            BiyuyoTheme {
                var selected by remember { mutableIntStateOf(initialIndex) }
                SegmentedToggle(
                    options = iconOptions,
                    selectedIndex = selected,
                    onSelect = {
                        calls += it
                        selected = it
                    },
                    enabled = enabled,
                )
            }
        }
    }

    @Test
    fun `a disabled toggle ignores a tap and keeps its selection`() {
        val calls = mutableListOf<Int>()
        setIconToggle(initialIndex = 1, enabled = false, calls = calls)

        composeTestRule.onNodeWithText("Ingreso").performClick()

        assertEquals(emptyList(), calls)
        composeTestRule.onNodeWithText("Gasto").assertIsSelected()
        composeTestRule.onNodeWithText("Ingreso").assertIsNotSelected()
    }

    @Test
    fun `an enabled icon toggle moves the selection to the tapped option`() {
        val calls = mutableListOf<Int>()
        setIconToggle(initialIndex = 1, enabled = true, calls = calls)

        composeTestRule.onNodeWithText("Ingreso").performClick()

        assertEquals(listOf(0), calls)
        composeTestRule.onNodeWithText("Ingreso").assertIsSelected()
        composeTestRule.onNodeWithText("Gasto").assertIsNotSelected()
    }

    @Test
    fun `every icon option shows its label`() {
        setIconToggle(initialIndex = 0, enabled = true, calls = mutableListOf())

        iconOptions.forEach { option ->
            composeTestRule.onNodeWithText(option.label).assertIsDisplayed()
        }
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
