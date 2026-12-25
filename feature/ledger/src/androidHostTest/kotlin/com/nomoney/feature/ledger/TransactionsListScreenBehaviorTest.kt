package com.nomoney.feature.ledger

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import kotlinx.datetime.LocalDate
import androidx.compose.ui.test.performTextInput
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.todayIn
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.TransactionAccount
import com.nomoney.reporting.domain.TransactionListItem
import com.nomoney.reporting.domain.TransactionSubtitle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * [TransactionsListScreen] proper — no Koin, no ViewModel; [TransactionsListViewModel]'s own
 * `commonTest` covers the state machine, and this only proves a given [TransactionsListUiState]
 * renders correctly, mirroring [DashboardScreenBehaviorTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransactionsListScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun item(
        id: String,
        payee: String? = "Comercio $id",
        subtitle: TransactionSubtitle = TransactionSubtitle.Categorized("Comida", "Efectivo"),
        tagCount: Int = 0,
        debtInfo: DebtInfo? = null,
        reconciliationStatus: ReconciliationStatus = ReconciliationStatus.UNRECONCILED,
        occurredAt: Instant = Instant.parse("2026-01-05T00:00:00Z"),
    ) = TransactionListItem(
        id = id,
        entryType = EntryType.EXPENSE,
        payee = payee,
        note = null,
        subtitle = subtitle,
        amount = Money(BigDecimal.parseString("-40"), usd),
        occurredAt = occurredAt,
        tagCount = tagCount,
        debtInfo = debtInfo,
        reconciliationStatus = reconciliationStatus,
    )

    private fun setContent(
        state: TransactionsListUiState,
        onQueryChange: (String) -> Unit = {},
        onRetry: () -> Unit = {},
        onAddEntry: () -> Unit = {},
        onEntryClick: (String) -> Unit = {},
        onBack: (() -> Unit)? = null,
    ) {
        composeTestRule.setContent {
            NoMoneyTheme {
                TransactionsListScreen(
                    state = state,
                    onQueryChange = onQueryChange,
                    onRetry = onRetry,
                    onAddEntry = onAddEntry,
                    onEntryClick = onEntryClick,
                    onBack = onBack,
                )
            }
        }
    }

    @Test
    fun `bank menu keeps multiple distinct selections and clears only banks`() {
        val options = listOf(TransactionAccount("a", "Banco"), TransactionAccount("b", "Banco"))
        var ids by mutableStateOf(emptySet<String>())
        composeTestRule.setContent {
            NoMoneyTheme {
                TransactionsListScreen(
                    state = TransactionsListUiState.EmptySearch(query = "consulta", accountOptions = options, selectedAccountIds = ids),
                    onQueryChange = {},
                    onRetry = {},
                    onAccountIdToggled = { id -> ids = if (id in ids) ids - id else ids + id },
                    onClearAccounts = { ids = emptySet() },
                )
            }
        }
        composeTestRule.onNodeWithText("TODOS LOS BANCOS ▾").performClick()
        composeTestRule.onNodeWithText("Banco (1)").assertIsDisplayed().assertIsOff().performClick()
        composeTestRule.onNodeWithText("Banco (2)").assertIsDisplayed().assertIsOff().performClick()
        composeTestRule.onNodeWithText("Banco (1)").assertIsOn()
        composeTestRule.onNodeWithText("Banco (2)").assertIsOn()
        kotlin.test.assertEquals(setOf("a", "b"), ids)
        composeTestRule.onNodeWithText("Todos los bancos").performClick()
        kotlin.test.assertEquals(emptySet(), ids)
        composeTestRule.onNodeWithText("Todos los bancos").assertIsOn()
    }

    @Test
    fun `the empty-no-data state shows its title and cta`() {
        setContent(TransactionsListUiState.EmptyNoData)

        composeTestRule.onNodeWithText(TransactionsListLabels.EMPTY_NO_DATA_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(TransactionsListLabels.EMPTY_NO_DATA_CTA).assertIsDisplayed()
    }

    @Test
    fun `the failed state shows a retry action`() {
        setContent(TransactionsListUiState.Failed)

        composeTestRule.onNodeWithText(DashboardLabels.RETRY).assertIsDisplayed()
    }

    @Test
    fun `the screen derives a section heading from the transaction date`() {
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        val sections = listOf(
            TransactionSection(label = "ignored", items = listOf(item("e1", occurredAt = today.atStartOfDayIn(zone)))),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        composeTestRule.onNodeWithText("Hoy", ignoreCase = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `scrolling reveals the earlier date group after the later one`() {
        val zone = TimeZone.currentSystemDefault()
        val year = Clock.System.todayIn(zone).year - 1
        val sections = listOf(16, 14).map { day ->
            val instant = LocalDate(year, 1, day).atStartOfDayIn(zone)
            TransactionSection(label = "ignored", items = listOf(item("e$day", occurredAt = instant)))
        }
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        val later = hasText("16 de enero de $year", ignoreCase = true)
        val earlier = hasText("14 de enero de $year", ignoreCase = true)
        composeTestRule.onNode(later).performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction() and hasAnyDescendant(later))
            .performScrollToNode(earlier)
        composeTestRule.onNode(earlier).assertIsDisplayed()
    }

    @Test
    fun `the populated state renders every row across every section`() {
        val sections = listOf(
            TransactionSection(label = "Hoy", items = (1..3).map { item("e$it") }),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        val rows = composeTestRule.onAllNodesWithTag(transactionsListEntryRowTestTag)
        rows.assertCountEquals(3)
        rows[2].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a row with tags shows a tag-count badge under its subtitle`() {
        val sections = listOf(
            TransactionSection(label = "Hoy", items = listOf(item("e1", tagCount = 2))),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        // `StatusBadge` uppercases its text (same as `StatusBadgeBehaviorTest`'s own assertions).
        composeTestRule.onNodeWithText(TransactionsListLabels.tagCountLabel(2), ignoreCase = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a row with debt info shows a debt badge`() {
        val debtInfo = DebtInfo(
            direction = DebtDirection.OWE,
            counterpartyName = "Ana",
            status = DebtStatus.OPEN,
            settledAt = null,
        )
        val sections = listOf(
            TransactionSection(label = "Hoy", items = listOf(item("e1", debtInfo = debtInfo))),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        composeTestRule.onNodeWithText(TransactionsListLabels.debtLabel(debtInfo), ignoreCase = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a reconciled row shows a reconciliation badge`() {
        val sections = listOf(
            TransactionSection(
                label = "Hoy",
                items = listOf(item("e1", reconciliationStatus = ReconciliationStatus.RECONCILED)),
            ),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        composeTestRule.onAllNodesWithTag(transactionsListEntryRowTestTag)[0].performScrollTo()
        composeTestRule
            .onNodeWithText(TransactionsListLabels.reconciliationLabel(ReconciliationStatus.RECONCILED).uppercase())
            .assertIsDisplayed()
    }

    @Test
    fun `a row with no badges shows no badge content`() {
        val sections = listOf(
            TransactionSection(label = "Hoy", items = listOf(item("e1"))),
        )
        setContent(TransactionsListUiState.Populated(sections = sections, query = ""))

        composeTestRule.onNodeWithText(TransactionsListLabels.tagCountLabel(1)).assertDoesNotExist()
    }

    @Test
    fun `the empty-search state shows the emptyFiltered copy instead of a blank scroll area`() {
        setContent(TransactionsListUiState.EmptySearch(query = "zzz"))

        composeTestRule.onNodeWithText(TransactionsListLabels.EMPTY_SEARCH_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(TransactionsListLabels.EMPTY_SEARCH_CTA).assertIsDisplayed()
    }

    @Test
    fun `tapping limpiar filtros clears the search query`() {
        var lastQuery: String? = null
        setContent(
            state = TransactionsListUiState.EmptySearch(query = "zzz"),
            onQueryChange = { lastQuery = it },
        )

        composeTestRule.onNodeWithText(TransactionsListLabels.EMPTY_SEARCH_CTA).performClick()

        kotlin.test.assertEquals("", lastQuery)
    }

    @Test
    fun `tapping a row reports that specific row's id rather than the first row's`() {
        // Three distinct rows, tap the third: a stub always reporting the
        // first/placeholder id would make this test fail exactly the way a
        // real regression would.
        val sections = listOf(
            TransactionSection(label = "Hoy", items = (1..3).map { item("e$it") }),
        )
        var lastClickedId: String? = null
        setContent(
            state = TransactionsListUiState.Populated(sections = sections, query = ""),
            onEntryClick = { lastClickedId = it },
        )

        composeTestRule.onAllNodesWithTag(transactionsListEntryRowTestTag)[2].performScrollTo().performClick()

        kotlin.test.assertEquals("e3", lastClickedId)
    }

    @Test
    fun `typing into the search field reports the new query`() {
        var lastQuery: String? = null
        val sections = listOf(TransactionSection(label = "Hoy", items = listOf(item("e1"))))
        setContent(
            state = TransactionsListUiState.Populated(sections = sections, query = ""),
            onQueryChange = { lastQuery = it },
        )

        composeTestRule
            .onNodeWithContentDescription(TransactionsListLabels.SEARCH_LABEL)
            .performTextInput("café")

        kotlin.test.assertEquals("café", lastQuery)
    }

    @Test
    fun `a null onBack renders no top bar`() {
        setContent(TransactionsListUiState.EmptyNoData, onBack = null)

        composeTestRule.onNodeWithText(TransactionsListLabels.TITLE).assertDoesNotExist()
    }

    @Test
    fun `a non-null onBack renders the top bar with its title`() {
        setContent(TransactionsListUiState.EmptyNoData, onBack = {})

        composeTestRule.onNodeWithText(TransactionsListLabels.TITLE, ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun `tapping the back affordance invokes onBack`() {
        var backCalled = false
        setContent(TransactionsListUiState.EmptyNoData, onBack = { backCalled = true })

        composeTestRule
            .onNodeWithContentDescription(TransactionsListLabels.BACK_CONTENT_DESCRIPTION)
            .performClick()

        kotlin.test.assertTrue(backCalled, "onBack was not invoked")
    }
}
