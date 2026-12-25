package com.nomoney.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.ui.ScreenshotFrame
import com.nomoney.ui.icon.NoMoneyIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme with a two-row group, mirroring the Fields
 * `GlassSurface` card D6 describes: the first row keeps its default
 * outline-soft bottom divider (a non-last row) and the second row passes
 * `showDivider = false` (the group's last row) — proving the two arms render
 * distinctly rather than the same frame captured twice (Test Integrity
 * rule 6).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DetailRowScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a two-row group renders a divider on all but the last row in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    DetailRow(
                        label = "Cuenta",
                        value = "Banco Principal",
                        leading = {
                            NoMoneyIcon(
                                icon = NoMoneySemanticIcons.transfer,
                                contentDescription = null,
                                tint = NoMoneyTheme.semanticColors.transfer.fg,
                            )
                        },
                    )
                    DetailRow(
                        label = "Categoría",
                        value = "Comida",
                        trailing = { BasicText(text = "50%") },
                        showDivider = false,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a two-row group renders a divider on all but the last row in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    DetailRow(
                        label = "Cuenta",
                        value = "Banco Principal",
                        leading = {
                            NoMoneyIcon(
                                icon = NoMoneySemanticIcons.transfer,
                                contentDescription = null,
                                tint = NoMoneyTheme.semanticColors.transfer.fg,
                            )
                        },
                    )
                    DetailRow(
                        label = "Categoría",
                        value = "Comida",
                        trailing = { BasicText(text = "50%") },
                        showDivider = false,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    /**
     * A clickable row (the account/category/date picker shape) renders a
     * trailing caret alongside its leading icon — proving the caret arm
     * visually, distinct from the read-only two-row group above (Test
     * Integrity rule 6).
     */
    @Test
    fun `a clickable row renders a trailing caret in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                DetailRow(
                    label = "Cuenta",
                    value = "Banco Principal",
                    leading = {
                        NoMoneyIcon(
                            icon = NoMoneySemanticIcons.transfer,
                            contentDescription = null,
                            tint = NoMoneyTheme.semanticColors.transfer.fg,
                        )
                    },
                    showDivider = false,
                    onClick = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a clickable row renders a trailing caret in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                DetailRow(
                    label = "Cuenta",
                    value = "Banco Principal",
                    leading = {
                        NoMoneyIcon(
                            icon = NoMoneySemanticIcons.transfer,
                            contentDescription = null,
                            tint = NoMoneyTheme.semanticColors.transfer.fg,
                        )
                    },
                    showDivider = false,
                    onClick = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
