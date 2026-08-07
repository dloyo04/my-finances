package com.myfinances.feature.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.CategoryShare
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.DashboardSummary
import com.myfinances.reporting.domain.RecentEntry
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

/**
 * A calibration, not a token — see `feature/onboarding`'s `OnboardingScreenshotTest`
 * for the same reasoning: it approximates the smallest phone this app targets, and
 * bounds the capture by a VIEWPORT rather than by its own content.
 */
private val phoneViewport = DpSize(width = 360.dp, height = 640.dp)

/**
 * A duplicate of `core/ui`'s `ScreenshotFrame` / `feature/onboarding`'s
 * `OnboardingFrame` rather than a reuse of either: test source sets are not
 * published, so a consumer module cannot import another module's test code.
 * `BiyuyoTheme` paints no background of its own, so the explicit fill is what
 * keeps a dark-theme capture from rendering light-on-light against the
 * unpainted host window.
 */
@Composable
private fun DashboardFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(phoneViewport)
                .background(BiyuyoTheme.colors.background),
        ) {
            content()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DashboardScreenshotTest {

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
        totalBalance = Money(BigDecimal.parseString("1200.50"), usd),
        cashFlow = Money(BigDecimal.parseString("200"), usd),
    )

    private fun recentEntry(id: String, day: Int) = RecentEntry(
        id = id,
        entryType = if (day % 2 == 0) EntryType.INCOME else EntryType.EXPENSE,
        payee = "Movimiento $id",
        categoryId = "cat-1",
        amount = Money(BigDecimal.parseString(if (day % 2 == 0) "150" else "-40"), usd),
        occurredAt = Instant.parse("2026-01-${day.toString().padStart(2, '0')}T00:00:00Z"),
    )

    private fun categoryShare(id: String?, name: String, percent: String) = CategoryShare(
        categoryId = id,
        categoryName = name,
        amount = Money(BigDecimal.parseString("10"), usd),
        sharePercent = BigDecimal.parseString(percent),
    )

    private fun populatedHome() = DashboardHome(
        summary = summary(),
        recentEntries = (1..5).map { recentEntry("e$it", it) },
        categoryShares = listOf(
            categoryShare("c1", "Comida", "35"),
            categoryShare("c2", "Transporte", "25"),
            categoryShare("c3", "Ocio", "15"),
            categoryShare("c4", "Servicios", "15"),
            categoryShare("c5", "Salud", "5"),
            categoryShare(null, "Otros", "5"),
        ),
        incomeShare = BigDecimal.parseString("0.625"),
        hasNoEntries = false,
    )

    @Test
    fun `the empty state renders in light theme`() {
        composeTestRule.setContent {
            DashboardFrame {
                DashboardScreen(state = DashboardUiState.Empty, onRetry = {}, onAddEntry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty state renders in dark theme`() {
        composeTestRule.setContent {
            DashboardFrame(darkTheme = true) {
                DashboardScreen(state = DashboardUiState.Empty, onRetry = {}, onAddEntry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the populated state renders in light theme`() {
        composeTestRule.setContent {
            DashboardFrame {
                DashboardScreen(state = DashboardUiState.Populated(populatedHome()), onRetry = {}, onAddEntry = {})
            }
        }

        // Lets the donut's entrance sweep (an `Animatable` driven by the
        // Compose test clock) settle before the capture, same reasoning as
        // `DonutChartScreenshotTest`.
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the populated state renders in dark theme`() {
        composeTestRule.setContent {
            DashboardFrame(darkTheme = true) {
                DashboardScreen(state = DashboardUiState.Populated(populatedHome()), onRetry = {}, onAddEntry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}
