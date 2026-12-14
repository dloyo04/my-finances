package com.nomoney.ui.chart

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/**
 * Content/behavior only — the arcs themselves are pixel-only Canvas draws
 * with no semantics nodes to assert against; [DonutChartScreenshotTest]
 * proves those instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DonutChartBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `slices render one legend row per input in the same order`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DonutChart(
                    slices = listOf(
                        DonutSlice(value = 50f, color = NoMoneyTheme.colors.primary, label = "Comida"),
                        DonutSlice(value = 30f, color = NoMoneyTheme.colors.outline, label = "Transporte"),
                        DonutSlice(value = 20f, color = NoMoneyTheme.colors.onSurface3, label = "Otros"),
                    ),
                )
            }
        }

        val rows = composeTestRule.onAllNodesWithTag(donutLegendRowTestTag)
        rows.assertCountEquals(3)
        rows[0].onChildren().filterToOne(hasText("Comida")).assertIsDisplayed()
        rows[0].onChildren().filterToOne(hasText("50%")).assertIsDisplayed()
        rows[1].onChildren().filterToOne(hasText("Transporte")).assertIsDisplayed()
        rows[1].onChildren().filterToOne(hasText("30%")).assertIsDisplayed()
        rows[2].onChildren().filterToOne(hasText("Otros")).assertIsDisplayed()
        rows[2].onChildren().filterToOne(hasText("20%")).assertIsDisplayed()
    }

    @Test
    fun `an empty slice list renders no legend rows`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DonutChart(slices = emptyList())
            }
        }

        composeTestRule.onAllNodesWithTag(donutLegendRowTestTag).assertCountEquals(0)
    }

    @Test
    fun `legend percent is proportional to the total not the raw value`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                DonutChart(
                    slices = listOf(
                        DonutSlice(value = 1f, color = NoMoneyTheme.colors.primary, label = "A"),
                        DonutSlice(value = 1f, color = NoMoneyTheme.colors.outline, label = "B"),
                        DonutSlice(value = 2f, color = NoMoneyTheme.colors.onSurface3, label = "C"),
                    ),
                )
            }
        }

        val rows = composeTestRule.onAllNodesWithTag(donutLegendRowTestTag)
        rows[0].onChildren().filterToOne(hasText("25%")).assertIsDisplayed()
        rows[1].onChildren().filterToOne(hasText("25%")).assertIsDisplayed()
        rows[2].onChildren().filterToOne(hasText("50%")).assertIsDisplayed()
    }
}
