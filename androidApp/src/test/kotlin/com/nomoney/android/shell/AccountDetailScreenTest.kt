package com.nomoney.android.shell

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.feature.accounts.AccountBalanceItem
import com.nomoney.feature.accounts.AccountsScreen
import com.nomoney.feature.accounts.AccountsUiState
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertTrue
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w412dp-h915dp")
class AccountDetailScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `account detail separates title balance actions month search and day groups`() {
        val tz = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(tz)
        val usd = CurrencyCode("USD")
        val account = Account(
            id = "acc-1",
            name = "Cuenta Principal",
            accountType = AccountType.BANK,
            currency = usd,
            openingBalance = Money.zero(usd),
            openingDate = LocalDate(2025, 1, 1),
        )
        val firstDayInstant = LocalDateTime(today.year, today.month, 2, 10, 0).toInstant(tz)
        val secondDayInstant = LocalDateTime(today.year, today.month, 1, 15, 30).toInstant(tz)
        val movements = listOf(
            LedgerEntry(
                id = "e1",
                entryType = EntryType.EXPENSE,
                postings = listOf(Posting("p1", "e1", account.id, BigDecimal.parseString("-20"), usd)),
                occurredAt = firstDayInstant,
                recordedAt = firstDayInstant,
                payee = "Panadería",
            ),
            LedgerEntry(
                id = "e2",
                entryType = EntryType.INCOME,
                postings = listOf(Posting("p2", "e2", account.id, BigDecimal.parseString("100"), usd)),
                occurredAt = secondDayInstant,
                recordedAt = secondDayInstant,
                payee = "Nómina",
            ),
        )
        val item = AccountBalanceItem(
            account = account,
            balance = Money(BigDecimal.parseString("80.00"), usd),
            alertLevel = null,
            movements = movements,
        )

        compose.setContent {
            NoMoneyTheme {
                AccountsScreen(
                    state = AccountsUiState(isLoading = false, accounts = listOf(item)),
                    bcvUsdRate = null,
                    onCreateAccount = { _, _, _, _, _, _, _, _, _ -> },
                    onEditAccount = { _, _, _, _, _, _, _, _, _ -> },
                    onArchiveAccount = {},
                    onTransfer = { _, _, _, _, _ -> },
                    onReconcile = { _, _ -> },
                    onDismissMessage = {},
                )
            }
        }

        compose.onNodeWithText("Cuenta Principal").performScrollTo().performClick()

        compose.onNodeWithText("SALDO DISPONIBLE").assertIsDisplayed()
        compose.onNodeWithText("Transferir").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ajustar saldo").assertIsDisplayed()

        val titleBounds = compose.onNodeWithText("Cuenta Principal").fetchSemanticsNode().boundsInRoot
        val balanceLabelBounds = compose.onNodeWithText("SALDO DISPONIBLE").fetchSemanticsNode().boundsInRoot
        val transferBounds = compose.onNodeWithText("Transferir").fetchSemanticsNode().boundsInRoot
        val monthIncomeBounds = compose.onNodeWithText("INGRESOS · MES").performScrollTo().fetchSemanticsNode().boundsInRoot
        val searchBounds = compose.onNodeWithText("BUSCAR").performScrollTo().fetchSemanticsNode().boundsInRoot

        assertTrue(balanceLabelBounds.top - titleBounds.bottom >= 16f, "Title and balance label need clear vertical gap")
        assertTrue(transferBounds.top > balanceLabelBounds.bottom, "Action buttons must sit below balance")
        assertTrue(monthIncomeBounds.top - transferBounds.bottom >= 16f, "Month summary must be separated from action buttons")
        assertTrue(searchBounds.top - monthIncomeBounds.bottom >= 16f, "Search section must be separated from month summary")

        // Both positions must be measured in the same viewport after scrolling.
        compose.onNodeWithText("Nómina").performScrollTo().assertIsDisplayed()
        val firstEntryBounds = compose.onNodeWithText("Panadería").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val secondEntryBounds = compose.onNodeWithText("Nómina").fetchSemanticsNode().boundsInRoot
        assertTrue(secondEntryBounds.top - firstEntryBounds.bottom >= 20f, "Day groups must have generous separation")
    }
}
