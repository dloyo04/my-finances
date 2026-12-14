package com.nomoney.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.ScreenshotFrame
import com.nomoney.ui.badge.StatusBadge
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per theme with an expense and an income row stacked, proving
 * the icon-tile/title/amount paint pairing renders distinctly per semantic
 * role — mirroring [com.nomoney.ui.chip.ChipScreenshotTest]'s same-frame
 * comparison convention.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class EntryRowScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `expense and income rows render distinctly in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                Column {
                    EntryRow(
                        icon = { BasicText(text = "↑") },
                        iconContainerColor = NoMoneyTheme.semanticColors.expense.bg,
                        title = "Groceries",
                        subtitle = "Cash · Today",
                        amount = "−Bs. 640",
                        amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    )
                    EntryRow(
                        icon = { BasicText(text = "↓") },
                        iconContainerColor = NoMoneyTheme.semanticColors.income.bg,
                        title = "Salary",
                        subtitle = "Bank · Yesterday",
                        amount = "+USD 450",
                        amountColor = NoMoneyTheme.semanticColors.income.fg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `expense and income rows render distinctly in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    EntryRow(
                        icon = { BasicText(text = "↑") },
                        iconContainerColor = NoMoneyTheme.semanticColors.expense.bg,
                        title = "Groceries",
                        subtitle = "Cash · Today",
                        amount = "−Bs. 640",
                        amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    )
                    EntryRow(
                        icon = { BasicText(text = "↓") },
                        iconContainerColor = NoMoneyTheme.semanticColors.income.bg,
                        title = "Salary",
                        subtitle = "Bank · Yesterday",
                        amount = "+USD 450",
                        amountColor = NoMoneyTheme.semanticColors.income.fg,
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a row with badges renders them below the subtitle in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame {
                EntryRow(
                    icon = { BasicText(text = "↑") },
                    iconContainerColor = NoMoneyTheme.semanticColors.expense.bg,
                    title = "Groceries",
                    subtitle = "Cash · Today",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    badges = {
                        Row(horizontalArrangement = Arrangement.spacedBy(NoMoneyTheme.spacing.sm)) {
                            StatusBadge(text = "2 tags", colors = NoMoneyTheme.semanticColors.transfer)
                            StatusBadge(text = "Conciliado", colors = NoMoneyTheme.semanticColors.income)
                        }
                    },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a row with badges renders them below the subtitle in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                EntryRow(
                    icon = { BasicText(text = "↑") },
                    iconContainerColor = NoMoneyTheme.semanticColors.expense.bg,
                    title = "Groceries",
                    subtitle = "Cash · Today",
                    amount = "−Bs. 640",
                    amountColor = NoMoneyTheme.semanticColors.expense.fg,
                    badges = {
                        Row(horizontalArrangement = Arrangement.spacedBy(NoMoneyTheme.spacing.sm)) {
                            StatusBadge(text = "2 tags", colors = NoMoneyTheme.semanticColors.transfer)
                            StatusBadge(text = "Conciliado", colors = NoMoneyTheme.semanticColors.income)
                        }
                    },
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
