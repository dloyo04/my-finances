package com.myfinances.feature.ledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.designsystem.BiyuyoTheme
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
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * [TransactionDetailScreen] proper — no Koin, no ViewModel; [TransactionDetailViewModel]'s own
 * `commonTest` covers the state machine, and this only proves a given [TransactionDetailUiState]
 * renders correctly, mirroring [TransactionsListScreenBehaviorTest].
 *
 * Dock visibility while this screen is on top of the back stack is `androidApp`'s own concern
 * ([com.myfinances.android.shell.BiyuyoShell] renders the dock unconditionally, D7) and is already
 * covered by `BiyuyoShellBehaviorTest` — `:feature:ledger` has no dependency on the shell or the
 * dock, so it cannot assert that here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransactionDetailScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun money(amount: String) = Money(BigDecimal.parseString(amount), usd)

    private fun detail(
        entryType: EntryType = EntryType.EXPENSE,
        payee: String? = "Café Central",
        note: String? = "Reunión de trabajo",
        amount: Money = money("-40"),
        archivedAt: Instant? = null,
        accounts: TransactionAccounts = TransactionAccounts.Single(name = "Efectivo", isArchived = false),
        categorization: TransactionCategorization = TransactionCategorization.Categorized(
            name = "Comida",
            icon = null,
            isArchived = false,
        ),
        tags: List<String> = emptyList(),
    ) = TransactionDetail(
        id = "e1",
        entryType = entryType,
        payee = payee,
        note = note,
        amount = amount,
        occurredAt = Instant.parse("2026-03-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-03-05T00:00:00Z"),
        archivedAt = archivedAt,
        accounts = accounts,
        categorization = categorization,
        tags = tags,
        debtInfo = null,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    private fun setContent(
        state: TransactionDetailUiState,
        onRetry: () -> Unit = {},
        onBack: () -> Unit = {},
        onEdit: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                TransactionDetailScreen(state = state, onRetry = onRetry, onBack = onBack, onEdit = onEdit)
            }
        }
    }

    @Test
    fun `a transfer shows both the source and destination account names`() {
        val transfer = TransactionAccounts.Transfer(
            fromName = "Efectivo",
            fromIsArchived = false,
            toName = "Banco Principal",
            toIsArchived = false,
            movedAmount = money("40"),
        )
        setContent(TransactionDetailUiState.Populated(detail(entryType = EntryType.TRANSFER, accounts = transfer)))

        composeTestRule.onNodeWithText("Efectivo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banco Principal").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `every split allocation line renders even the one that needs scrolling into view`() {
        val split = TransactionCategorization.Split(
            lines = listOf(
                CategoryAllocationLine(categoryName = "Comida", icon = null, isArchived = false, amount = money("-10")),
                CategoryAllocationLine(categoryName = "Transporte", icon = null, isArchived = false, amount = money("-10")),
                CategoryAllocationLine(categoryName = "Ocio", icon = null, isArchived = false, amount = money("-20")),
            ),
        )
        setContent(TransactionDetailUiState.Populated(detail(categorization = split)))

        composeTestRule.onNodeWithText("Comida").assertIsDisplayed()
        composeTestRule.onNodeWithText("Transporte").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ocio").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an archived entry shows the archived badge`() {
        setContent(TransactionDetailUiState.Populated(detail(archivedAt = Instant.parse("2026-03-06T00:00:00Z"))))

        composeTestRule.onNodeWithText(TransactionDetailLabels.ARCHIVED_BADGE.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `an active entry shows no archived badge`() {
        setContent(TransactionDetailUiState.Populated(detail(archivedAt = null)))

        composeTestRule.onNodeWithText(TransactionDetailLabels.ARCHIVED_BADGE.uppercase()).assertDoesNotExist()
    }

    @Test
    fun `an absent payee and note render no row for either field`() {
        setContent(TransactionDetailUiState.Populated(detail(payee = null, note = null)))

        composeTestRule.onNodeWithText(TransactionDetailLabels.PAYEE_LABEL).assertDoesNotExist()
        composeTestRule.onNodeWithText(TransactionDetailLabels.NOTE_LABEL).assertDoesNotExist()
    }

    @Test
    fun `a present payee and note each render their own row`() {
        setContent(TransactionDetailUiState.Populated(detail(payee = "Café Central", note = "Reunión de trabajo")))

        composeTestRule.onNodeWithText(TransactionDetailLabels.PAYEE_LABEL).assertIsDisplayed()
        composeTestRule.onNodeWithText("Café Central").assertIsDisplayed()
        composeTestRule.onNodeWithText(TransactionDetailLabels.NOTE_LABEL).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Reunión de trabajo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the failed state's retry action invokes the callback`() {
        var retried = false
        setContent(TransactionDetailUiState.Failed, onRetry = { retried = true })

        composeTestRule.onNodeWithText(DashboardLabels.RETRY).performClick()

        assertEquals(true, retried)
    }

    @Test
    fun `an active non-adjustment entry shows the edit affordance`() {
        setContent(TransactionDetailUiState.Populated(detail(archivedAt = null, entryType = EntryType.EXPENSE)))

        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION).assertIsDisplayed()
    }

    @Test
    fun `an archived entry shows no edit affordance`() {
        setContent(
            TransactionDetailUiState.Populated(
                detail(archivedAt = Instant.parse("2026-03-06T00:00:00Z"), entryType = EntryType.EXPENSE),
            ),
        )

        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `a reconciliation adjustment entry shows no edit affordance`() {
        setContent(TransactionDetailUiState.Populated(detail(archivedAt = null, entryType = EntryType.ADJUSTMENT)))

        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `tapping the edit affordance invokes the callback`() {
        var edited = false
        setContent(
            TransactionDetailUiState.Populated(detail(archivedAt = null, entryType = EntryType.EXPENSE)),
            onEdit = { edited = true },
        )

        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.EDIT_CONTENT_DESCRIPTION).performClick()

        assertEquals(true, edited)
    }
}
