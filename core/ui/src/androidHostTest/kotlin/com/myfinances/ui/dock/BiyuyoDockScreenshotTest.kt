package com.myfinances.ui.dock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * There were no dock goldens before this file: `SpaceEvenly` -> `SpaceAround`
 * and the new center slot are both purely visual changes a behavior test
 * cannot see, so this is the dock's FIRST screenshot coverage, not a
 * re-record of an existing one.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoDockScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val items = listOf(
        DockItem(label = "Inicio", icon = BiyuyoSemanticIcons.income),
        DockItem(label = "Cuentas", icon = BiyuyoSemanticIcons.transfer),
        DockItem(label = "Reportes", icon = BiyuyoSemanticIcons.expense),
        DockItem(label = "Más", icon = BiyuyoSemanticIcons.adjustment),
    )

    @Test
    fun `a dock with a centered FAB slot renders in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = {},
                    center = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(BiyuyoTheme.colors.primary, CircleShape),
                        )
                    },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a dock with a centered FAB slot renders in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                BiyuyoDock(
                    items = items,
                    selectedIndex = 0,
                    onSelect = {},
                    center = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(BiyuyoTheme.colors.primary, CircleShape),
                        )
                    },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a dock without a center slot renders unchanged`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                BiyuyoDock(items = items, selectedIndex = 1, onSelect = {})
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
