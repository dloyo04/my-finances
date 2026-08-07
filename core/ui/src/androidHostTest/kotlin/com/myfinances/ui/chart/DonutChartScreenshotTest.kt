package com.myfinances.ui.chart

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme: 5 named category slices at
 * [BiyuyoTheme.categoryPalette]'s cap plus one "Otros" bucket (design D-C).
 * The arcs and their fills are pixel-only — [DonutChartBehaviorTest] cannot
 * prove they paint distinctly, only this golden can.
 *
 * `waitForIdle()` lets the ring's entrance sweep (an [androidx.compose.animation.core.Animatable]
 * driven by the Compose test clock) settle to its final angle before the
 * capture, so the golden always records the resolved wedges, never a
 * mid-flight frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DonutChartScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `five named categories and one Otros bucket render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                DonutChart(slices = sampleCategorySlices(BiyuyoTheme.categoryPalette, BiyuyoTheme.colors.onSurface3))
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `five named categories and one Otros bucket render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                DonutChart(slices = sampleCategorySlices(BiyuyoTheme.categoryPalette, BiyuyoTheme.colors.onSurface3))
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}

private fun sampleCategorySlices(
    palette: List<androidx.compose.ui.graphics.Color>,
    otrosColor: androidx.compose.ui.graphics.Color,
) = listOf(
    DonutSlice(value = 35f, color = palette[0], label = "Comida"),
    DonutSlice(value = 25f, color = palette[1], label = "Transporte"),
    DonutSlice(value = 15f, color = palette[2], label = "Ocio"),
    DonutSlice(value = 15f, color = palette[3], label = "Servicios"),
    DonutSlice(value = 5f, color = palette[4], label = "Salud"),
    DonutSlice(value = 5f, color = otrosColor, label = "Otros"),
)
