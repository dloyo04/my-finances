package com.nomoney.android.shell

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.feature.ledger.DashboardBankDraftItem
import com.nomoney.feature.ledger.DashboardLabels
import com.nomoney.feature.ledger.DashboardScreen
import com.nomoney.feature.ledger.DashboardUiState
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.DashboardHome
import com.nomoney.reporting.domain.DashboardSummary
import com.nomoney.reporting.domain.RecentEntry
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PendingDraftsHomeTest {
    @get:Rule val compose = createComposeRule()
    private val drafts = listOf(DashboardBankDraftItem("bank", "Banco sintético", "EXPENSE", "12", "USD", "Nota sintética"))

    private fun home(): DashboardHome {
        val usd = CurrencyCode("USD")
        fun money(value: String) = Money(BigDecimal.parseString(value), usd)
        return DashboardHome(
            summary = DashboardSummary(
                from = LocalDate(2026, 1, 1), to = LocalDate(2026, 1, 20), reportingCurrency = usd,
                totalIncome = money("500"), totalExpenses = money("300"), netSavings = money("200"),
                accountBalances = emptyList(), totalBalance = money("1200"), cashFlow = money("200"),
            ),
            recentEntries = listOf(RecentEntry("entry", EntryType.EXPENSE, "Comercio sintético", null, money("-40"), Instant.parse("2026-01-10T00:00:00Z"))),
            categoryShares = emptyList(), incomeShare = BigDecimal.parseString("0.625"), hasNoEntries = false,
        )
    }

    private fun show(state: DashboardUiState, pending: List<DashboardBankDraftItem> = drafts) {
        compose.setContent {
            NoMoneyTheme {
                NoMoneyShell(
                    dashboard = { _, _, _, _, _, _, _, openPending ->
                        DashboardScreen(state = state, onRetry = {}, pendingBankDrafts = pending, onOpenPendingDrafts = openPending)
                    },
                    movements = { _, _ -> }, settings = {}, categories = { _, _ -> }, sources = { _, _ -> },
                    categoryForm = { _, _, _, _ -> }, sourceForm = { _, _, _ -> },
                    transactionDetail = { _, _, _ -> }, editTransaction = { _, _, _ -> },
                    pendingDrafts = { onBack, _ -> PendingDraftsScreen(emptyList(), onBack, {}, {}) },
                )
            }
        }
    }

    private fun verifyButtonAfter(primaryText: String) {
        compose.onNodeWithText("MOVIMIENTOS DETECTADOS (1)").assertDoesNotExist()
        compose.onNodeWithText("Banco sintético", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Nota sintética").assertDoesNotExist()
        compose.onNodeWithText("GASTOS POR CONFIRMAR").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1 PENDIENTE").assertIsDisplayed()
        val button = compose.onNodeWithText("Ver gastos por confirmar")
        button.performScrollTo().assertIsDisplayed()
        // Scroll past the floating dock: performScrollTo only clears the viewport edge.
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.25f) }
        button.assertIsDisplayed()
        val buttonY = button.fetchSemanticsNode().positionInRoot.y
        val primaryY = compose.onNodeWithText(primaryText).fetchSemanticsNode().positionInRoot.y
        assertTrue(buttonY > primaryY, "pending access must follow primary content")
        button.performClick()
        compose.onNodeWithText("Sin pendientes").assertIsDisplayed()
    }

    @Test fun mixedIncomeAndExpenseCountIsClearlyDescribedAsAllMovements() {
        val mixed = drafts + DashboardBankDraftItem("voice", "Voz sintética", "INCOME", "8", "USD", "Ingreso sintético")
        show(DashboardUiState.Populated(home()), mixed)
        compose.onNodeWithText("GASTOS POR CONFIRMAR").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2 PENDIENTES").assertIsDisplayed()
        compose.onNodeWithText("El total incluye todos los movimientos detectados, como gastos e ingresos.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Voz sintética", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Ingreso sintético").assertDoesNotExist()
    }

    @Test fun populatedHomeShowsOnlyPendingAccessAfterRecentMovements() {
        show(DashboardUiState.Populated(home()))
        verifyButtonAfter(DashboardLabels.RECENT_MOVEMENTS_TITLE)
    }

    @Test fun emptyHomeShowsPendingAccessAfterEmptyState() {
        show(DashboardUiState.Empty)
        verifyButtonAfter(DashboardLabels.EMPTY_TITLE)
    }
}
