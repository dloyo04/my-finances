package com.myfinances.ui.badge

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.SemanticColors
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — no pixels. The solid-vs-glass fill difference is
 * proven by [StatusBadgeScreenshotTest] instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StatusBadgeBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val incomeColors = SemanticColors(fg = Color(0xFF1F6F54), bg = Color(0xFFDCEEE4))

    @Test
    fun `renders the given text in uppercase`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                StatusBadge(text = "Activo", colors = incomeColors)
            }
        }

        composeTestRule.onAllNodesWithText("ACTIVO").assertCountEquals(1)
    }

    @Test
    fun `a null background tint still renders its text`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                StatusBadge(text = "Ajuste", colors = SemanticColors(fg = incomeColors.fg, bg = null))
            }
        }

        composeTestRule.onAllNodesWithText("AJUSTE").assertCountEquals(1)
    }

    @Test
    fun `an explicit style still renders its text`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                StatusBadge(text = "Activo", colors = incomeColors, style = SolidSurfaceStyle)
            }
        }

        composeTestRule.onAllNodesWithText("ACTIVO").assertCountEquals(1)
    }
}
