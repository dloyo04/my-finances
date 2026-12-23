package com.nomoney.feature.ledger

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.CategoryShare
import com.nomoney.reporting.domain.DashboardHome
import com.nomoney.reporting.domain.DashboardSummary
import com.nomoney.reporting.domain.RecentEntry
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * [DashboardScreen] proper — no Koin, no ViewModel, [DashboardViewModel]'s own
 * `commonTest` covers the state machine; this only proves a given
 * [DashboardUiState] renders correctly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DashboardScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun summary() = DashboardSummary(
        from = LocalDate(2026, 1, 1),
        to = LocalDate(2026, 1, 20),
        reportingCurrency = usd,
        totalIncome = Money(BigDecimal.parseString("500"), usd),
        totalExpenses = Money(BigDecimal.parseString("300"), usd),
        netSavings = Money(BigDecimal.parseString("200"), usd),
        accountBalances = emptyList(),
        totalBalance = Money(BigDecimal.parseString("1200"), usd),
        cashFlow = Money(BigDecimal.parseString("200"), usd),
    )

    private fun recentEntry(id: String, day: Int) = RecentEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        payee = "Comercio $id",
        categoryId = "cat-1",
        amount = Money(BigDecimal.parseString("-40"), usd),
        occurredAt = Instant.parse("2026-01-${day.toString().padStart(2, '0')}T00:00:00Z"),
    )

    private fun categoryShare(id: String?, name: String, percent: String) = CategoryShare(
        categoryId = id,
        categoryName = name,
        amount = Money(BigDecimal.parseString("10"), usd),
        sharePercent = BigDecimal.parseString(percent),
    )

    /** 5 named categories at the palette cap, plus one "Otros" bucket (design D-C). */
    private fun sixCategoryShares() = listOf(
        categoryShare("c1", "Comida", "35"),
        categoryShare("c2", "Transporte", "25"),
        categoryShare("c3", "Ocio", "15"),
        categoryShare("c4", "Servicios", "15"),
        categoryShare("c5", "Salud", "5"),
        categoryShare(null, "Otros", "5"),
    )

    private fun populatedHome(recentEntries: List<RecentEntry> = (1..5).map { recentEntry("e$it", it) }) = DashboardHome(
        summary = summary(),
        recentEntries = recentEntries,
        categoryShares = sixCategoryShares(),
        incomeShare = BigDecimal.parseString("0.625"),
        hasNoEntries = false,
    )

    private fun setContent(
        state: DashboardUiState,
        onEntryClick: (String) -> Unit = {},
        onSeeAllTransactions: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            NoMoneyTheme {
                DashboardScreen(
                    state = state,
                    onRetry = {},
                    onAddEntry = {},
                    onEntryClick = onEntryClick,
                    onSeeAllTransactions = onSeeAllTransactions,
                )
            }
        }
    }

    @Test
    fun `the empty state shows the ledger-has-no-entries copy`() {
        setContent(DashboardUiState.Empty)

        composeTestRule.onNodeWithText(DashboardLabels.EMPTY_TITLE).assertIsDisplayed()
    }

    @Test
    fun `the populated state renders exactly the 5 recent entries the query returned`() {
        setContent(DashboardUiState.Populated(populatedHome()))

        val rows = composeTestRule.onAllNodesWithTag(dashboardEntryRowTestTag)
        rows.assertCountEquals(5)
        // The scrolling surface itself is what makes this a real assertion —
        // a fixed, unscrolled frame would only prove the first couple of rows.
        rows[4].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the populated state renders fewer rows when the query returns fewer entries`() {
        setContent(DashboardUiState.Populated(populatedHome(recentEntries = listOf(recentEntry("e1", 5)))))

        composeTestRule.onAllNodesWithTag(dashboardEntryRowTestTag).assertCountEquals(1)
    }

    @Test
    fun `home omits the category chart even when the query returns six slices`() {
        setContent(DashboardUiState.Populated(populatedHome()))

        // `"DonutChartLegendRow"` is `internal` inside `:core:ui`'s own module —
        // this cross-module test matches the semantics test tag by its literal
        // runtime value, the same value `DonutChart` sets via `Modifier.testTag`.
        composeTestRule.onAllNodesWithTag("DonutChartLegendRow").assertCountEquals(0)
    }

    @Test
    fun `the failed state shows a retry action`() {
        setContent(DashboardUiState.Failed)

        composeTestRule.onNodeWithText(DashboardLabels.RETRY).assertIsDisplayed()
    }

    @Test
    fun `tapping a recent entry reports that specific entry's id rather than the first entry's`() {
        // Five distinct rows, tap the third: a stub always reporting the
        // first/placeholder id would make this test fail exactly the way a
        // real regression would.
        var lastClickedId: String? = null
        setContent(
            state = DashboardUiState.Populated(populatedHome()),
            onEntryClick = { lastClickedId = it },
        )

        composeTestRule.onAllNodesWithTag(dashboardEntryRowTestTag)[2].performScrollTo().performClick()

        kotlin.test.assertEquals("e3", lastClickedId)
    }

    @Test
    fun `the populated state shows a see-all affordance beside the recent movements`() {
        setContent(DashboardUiState.Populated(populatedHome()))

        composeTestRule.onNodeWithText(DashboardLabels.SEE_ALL, substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `tapping see-all reports the tap rather than an entry id`() {
        var seeAllTapped = false
        setContent(
            state = DashboardUiState.Populated(populatedHome()),
            onSeeAllTransactions = { seeAllTapped = true },
        )

        composeTestRule.onNodeWithText(DashboardLabels.SEE_ALL, substring = true).performScrollTo().performClick()

        kotlin.test.assertTrue(seeAllTapped, "see-all was not reported")
    }
}
