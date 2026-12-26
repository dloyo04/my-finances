package com.nomoney.ui.dock

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Check the real center action and both horizontal rails against the painted theme. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NoMoneyDockScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val items = listOf(
        DockItem(label = "Inicio", icon = NoMoneySemanticIcons.income),
        DockItem(label = "Cuentas", icon = NoMoneySemanticIcons.transfer),
        DockItem(label = "Reportes", icon = NoMoneySemanticIcons.expense),
        DockItem(label = "Más", icon = NoMoneySemanticIcons.adjustment),
    )

    @Test
    fun `a dock with a centered FAB slot renders in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                NoMoneyDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = {},
                    center = { DockMatrixAction("Crear", onClick = {}) },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a dock with a centered FAB slot renders in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                NoMoneyDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = {},
                    center = { DockMatrixAction("Crear", onClick = {}) },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a dock without a center slot renders unchanged`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                NoMoneyDock(items = items, selectedIndex = 1, onSelect = {})
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
