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
import com.myfinances.reporting.domain.CategoryAllocationLine
import com.myfinances.reporting.domain.TransactionAccounts
import com.myfinances.reporting.domain.TransactionCategorization
import com.myfinances.reporting.domain.TransactionDetail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

/** A calibration, not a token — same reasoning as [DashboardScreenshotTest]'s own `phoneViewport`. */
private val phoneViewport = DpSize(width = 360.dp, height = 720.dp)

/**
 * A duplicate of [DashboardScreenshotTest]'s own `DashboardFrame` rather than a reuse of it: test
 * source sets are not published, so a consumer module cannot import another module's test code.
 * `BiyuyoTheme` paints no background of its own, so the explicit fill is what keeps a dark-theme
 * capture from rendering light-on-light against the unpainted host window (Test Integrity rule 5).
 */
@Composable
private fun TransactionDetailFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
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
class TransactionDetailScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun money(amount: String) = Money(BigDecimal.parseString(amount), usd)

    /**
     * One rich fixture exercising every branch the fields card can render at once — transfer
     * account rows AND a split allocation breakdown, plus tags, an open debt and a reconciled
     * status — rather than several thin fixtures, so a single golden pair proves the whole card.
     */
    private fun populatedDetail() = TransactionDetail(
        id = "e1",
        entryType = EntryType.TRANSFER,
        payee = "Ahorro mensual",
        note = "Transferencia programada",
        amount = money("-150"),
        occurredAt = Instant.parse("2026-03-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-03-05T00:00:00Z"),
        archivedAt = null,
        accounts = TransactionAccounts.Transfer(
            fromName = "Efectivo",
            fromIsArchived = false,
            toName = "Banco Principal",
            toIsArchived = false,
            movedAmount = money("150"),
        ),
        categorization = TransactionCategorization.Split(
            lines = listOf(
                CategoryAllocationLine(categoryName = "Comida", icon = null, isArchived = false, amount = money("-90")),
                CategoryAllocationLine(categoryName = "Transporte", icon = null, isArchived = false, amount = money("-60")),
            ),
        ),
        tags = listOf("mensual", "familia"),
        debtInfo = DebtInfo(
            direction = DebtDirection.OWE,
            counterpartyName = "Ana",
            status = DebtStatus.OPEN,
            settledAt = null,
        ),
        reconciliationStatus = ReconciliationStatus.RECONCILED,
    )

    @Test
    fun `the populated state renders in light theme`() {
        composeTestRule.setContent {
            TransactionDetailFrame {
                TransactionDetailScreen(
                    state = TransactionDetailUiState.Populated(populatedDetail()),
                    onRetry = {},
                    onBack = {},
                    onEdit = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the populated state renders in dark theme`() {
        composeTestRule.setContent {
            TransactionDetailFrame(darkTheme = true) {
                TransactionDetailScreen(
                    state = TransactionDetailUiState.Populated(populatedDetail()),
                    onRetry = {},
                    onBack = {},
                    onEdit = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}
