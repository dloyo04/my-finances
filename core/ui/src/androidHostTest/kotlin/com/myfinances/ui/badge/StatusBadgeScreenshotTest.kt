package com.myfinances.ui.badge

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.ScreenshotFrame
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme with the income/expense/transfer trio stacked
 * together, plus a dedicated golden proving `style` switches the pill's fill
 * tier — mirroring [com.myfinances.ui.button.ButtonsScreenshotTest]'s
 * same-frame-comparison convention.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StatusBadgeScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `income expense and transfer badges render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
                    StatusBadge(text = "Vencido", colors = BiyuyoTheme.semanticColors.expense)
                    StatusBadge(text = "Transferencia", colors = BiyuyoTheme.semanticColors.transfer)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `income expense and transfer badges render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
                    StatusBadge(text = "Vencido", colors = BiyuyoTheme.semanticColors.expense)
                    StatusBadge(text = "Transferencia", colors = BiyuyoTheme.semanticColors.transfer)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * Proves `style` actually switches the fill tier: the same badge, once
     * pinned to [SolidSurfaceStyle] and once left on the ambient (translucent)
     * style the parameter defaults to, stacked in one frame so a same-frame
     * diff makes the fill difference visible.
     *
     * The pin is what carries the test. An earlier version passed
     * `BiyuyoTheme.surfaceStyle` to one badge and nothing to the other — but
     * `BiyuyoTheme.surfaceStyle` IS `LocalSurfaceStyle.current`, which is
     * exactly what the parameter already defaults to, so the frame held one
     * badge drawn twice and could never have shown a difference.
     */
    @Test
    fun `badge fill switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    StatusBadge(
                        text = "Activo",
                        colors = BiyuyoTheme.semanticColors.income,
                        style = SolidSurfaceStyle,
                    )
                    StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `adjustment badge with a null background tint renders a neutral fill`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                StatusBadge(text = "Ajuste", colors = BiyuyoTheme.semanticColors.adjustment)
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
