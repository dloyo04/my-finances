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
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.TransactionListItem
import com.myfinances.reporting.domain.TransactionSubtitle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

/** A calibration, not a token — same reasoning as [DashboardScreenshotTest]'s own `phoneViewport`. */
private val phoneViewport = DpSize(width = 360.dp, height = 640.dp)

/**
 * A duplicate of [DashboardScreenshotTest]'s own `DashboardFrame` rather than a reuse of it: test
 * source sets are not published, so a consumer module cannot import another module's test code.
 * `BiyuyoTheme` paints no background of its own, so the explicit fill is what keeps a dark-theme
 * capture from rendering light-on-light against the unpainted host window.
 */
@Composable
private fun TransactionsListFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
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
class TransactionsListScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun item(id: String, day: Int, tagCount: Int = 0, debtInfo: DebtInfo? = null) = TransactionListItem(
        id = id,
        entryType = if (day % 2 == 0) EntryType.INCOME else EntryType.EXPENSE,
        payee = "Movimiento $id",
        note = null,
        subtitle = TransactionSubtitle.Categorized("Comida", "Efectivo"),
        amount = Money(BigDecimal.parseString(if (day % 2 == 0) "150" else "-40"), usd),
        occurredAt = Instant.parse("2026-01-${day.toString().padStart(2, '0')}T00:00:00Z"),
        tagCount = tagCount,
        debtInfo = debtInfo,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    private fun populatedState() = TransactionsListUiState.Populated(
        sections = listOf(
            TransactionSection(
                label = "Hoy",
                items = listOf(
                    item("e1", day = 6, tagCount = 2),
                    item(
                        "e2",
                        day = 6,
                        debtInfo = DebtInfo(
                            direction = DebtDirection.OWE,
                            counterpartyName = "Ana",
                            status = DebtStatus.OPEN,
                            settledAt = null,
                        ),
                    ),
                ),
            ),
            TransactionSection(label = "Ayer", items = listOf(item("e3", day = 5))),
        ),
        query = "",
    )

    @Test
    fun `the populated state renders in light theme`() {
        composeTestRule.setContent {
            TransactionsListFrame {
                TransactionsListScreen(state = populatedState(), onQueryChange = {}, onRetry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the populated state renders in dark theme`() {
        composeTestRule.setContent {
            TransactionsListFrame(darkTheme = true) {
                TransactionsListScreen(state = populatedState(), onQueryChange = {}, onRetry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty-no-data state renders in light theme`() {
        composeTestRule.setContent {
            TransactionsListFrame {
                TransactionsListScreen(state = TransactionsListUiState.EmptyNoData, onQueryChange = {}, onRetry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty-no-data state renders in dark theme`() {
        composeTestRule.setContent {
            TransactionsListFrame(darkTheme = true) {
                TransactionsListScreen(state = TransactionsListUiState.EmptyNoData, onQueryChange = {}, onRetry = {})
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty-search state renders in light theme`() {
        composeTestRule.setContent {
            TransactionsListFrame {
                TransactionsListScreen(
                    state = TransactionsListUiState.EmptySearch(query = "zzz"),
                    onQueryChange = {},
                    onRetry = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the empty-search state renders in dark theme`() {
        composeTestRule.setContent {
            TransactionsListFrame(darkTheme = true) {
                TransactionsListScreen(
                    state = TransactionsListUiState.EmptySearch(query = "zzz"),
                    onQueryChange = {},
                    onRetry = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}
