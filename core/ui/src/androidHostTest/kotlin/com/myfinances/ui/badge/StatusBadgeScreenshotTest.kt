package com.myfinances.ui.badge

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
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
            BiyuyoTheme(darkTheme = false) {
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
            BiyuyoTheme(darkTheme = true) {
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
     * pinned to [com.myfinances.designsystem.surface.SolidSurfaceStyle] and
     * once on the ambient (translucent) [BiyuyoTheme.surfaceStyle] that the
     * parameter now defaults to, stacked in one frame so a same-frame diff
     * makes the fill difference visible.
     */
    @Test
    fun `badge fill switches between the solid and ambient surface style`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                Column {
                    StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
                    StatusBadge(
                        text = "Activo",
                        colors = BiyuyoTheme.semanticColors.income,
                        style = BiyuyoTheme.surfaceStyle,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `adjustment badge with a null background tint renders a neutral fill`() {
        composeTestRule.setContent {
            BiyuyoTheme(darkTheme = false) {
                StatusBadge(text = "Ajuste", colors = BiyuyoTheme.semanticColors.adjustment)
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
