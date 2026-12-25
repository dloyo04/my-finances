package com.nomoney.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.TransactionAccount
import com.nomoney.reporting.domain.TransactionListItem
import com.nomoney.reporting.domain.TransactionSubtitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsListViewModelTest {

    // Standard, not Unconfined — same reasoning `DashboardViewModelTest` documents: Unconfined
    // runs eagerly to the first suspension, which would make every `advanceUntilIdle()` below
    // load-bearing for nothing and hide a Loading-state assertion depending on the coroutine
    // not having run yet.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val utc = TimeZone.UTC
    private val usd = CurrencyCode("USD")
    private val fixedToday = LocalDate(2026, 3, 12)

    private fun item(
        id: String,
        payee: String? = "Payee $id",
        note: String? = null,
        date: LocalDate = fixedToday,
    ) = TransactionListItem(
        id = id,
        entryType = EntryType.EXPENSE,
        payee = payee,
        note = note,
        subtitle = TransactionSubtitle.Uncategorized(accountName = "Efectivo"),
        amount = Money(BigDecimal.parseString("-10"), usd),
        occurredAt = date.atStartOfDayIn(utc),
        tagCount = 0,
        debtInfo = null,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    private fun viewModel(
        loadTransactionsList: LoadTransactionsList,
        today: () -> LocalDate = { fixedToday },
    ) = TransactionsListViewModel(loadTransactionsList = loadTransactionsList, today = today, timeZone = utc)

    @Test
    fun `account identities select multiple banks and either transfer endpoint alongside search`() = runTest(dispatcher) {
        val first = TransactionAccount("a", "Bank")
        val duplicate = TransactionAccount("b", "Bank")
        val third = TransactionAccount("c", "Other")
        val vm = viewModel(loadTransactionsList = {
            listOf(
                item("one", payee = "Match").copy(accounts = listOf(first)),
                item("two", payee = "Match").copy(accounts = listOf(duplicate)),
                item("transfer", payee = "Match").copy(accounts = listOf(duplicate, third)),
                item("hidden", payee = "Else").copy(accounts = listOf(first)),
            )
        })
        advanceUntilIdle()
        vm.onQueryChange("Match")
        vm.onAccountIdToggled("a")
        assertEquals(listOf("one"), (vm.state.value as TransactionsListUiState.Populated).sections.single().items.map { it.id })
        vm.onAccountIdToggled("c")
        val state = vm.state.value as TransactionsListUiState.Populated
        assertEquals(setOf("a", "c"), state.selectedAccountIds)
        assertEquals(listOf("one", "transfer"), state.sections.single().items.map { it.id })
        assertEquals(3, state.accountOptions.size)
        vm.onAccountIdToggled("a")
        assertEquals(listOf("transfer"), (vm.state.value as TransactionsListUiState.Populated).sections.single().items.map { it.id })
        vm.clearAllFilters()
        assertEquals(4, (vm.state.value as TransactionsListUiState.Populated).sections.single().items.size)
    }

    @Test
    fun `account clear preserves query tag and debt filters across refresh`() = runTest(dispatcher) {
        val debt = DebtInfo(DebtDirection.OWE, "Persona", DebtStatus.OPEN, null)
        val a = TransactionAccount("a", "Banco A")
        val b = TransactionAccount("b", "Banco B")
        val vm = viewModel(loadTransactionsList = {
            listOf(
                item("one", payee = "Pago").copy(accounts = listOf(a), tags = listOf("hogar"), debtInfo = debt),
                item("two", payee = "Pago").copy(accounts = listOf(b), tags = listOf("hogar"), debtInfo = debt),
                item("other", payee = "Pago").copy(accounts = listOf(b), tags = listOf("hogar")),
            )
        })
        advanceUntilIdle()
        vm.onQueryChange("Pago")
        vm.onTagSelected("hogar")
        vm.onDebtFilterChange(DebtFilter.ONLY_DEBT)
        vm.onAccountIdToggled("a")
        vm.refresh()
        advanceUntilIdle()
        var state = vm.state.value as TransactionsListUiState.Populated
        assertEquals(setOf("a"), state.selectedAccountIds)
        assertEquals(listOf("one"), state.sections.single().items.map { it.id })
        vm.clearAccountFilter()
        state = vm.state.value as TransactionsListUiState.Populated
        assertEquals(emptySet(), state.selectedAccountIds)
        assertEquals("Pago", state.query)
        assertEquals("hogar", state.selectedTag)
        assertEquals(DebtFilter.ONLY_DEBT, state.debtFilter)
        assertEquals(listOf("one", "two"), state.sections.single().items.map { it.id })
    }

    @Test
    fun `starts Loading before the query has a chance to resolve`() {
        val vm = viewModel(loadTransactionsList = { emptyList() })

        assertEquals(TransactionsListUiState.Loading, vm.state.value)
    }

    @Test
    fun `an empty ledger reaches EmptyNoData once the query resolves`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { emptyList() })

        advanceUntilIdle()

        assertEquals(TransactionsListUiState.EmptyNoData, vm.state.value)
    }

    @Test
    fun `a ledger with entries reaches Populated with every item grouped into sections`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { listOf(item("a"), item("b")) })

        advanceUntilIdle()

        val state = vm.state.value
        assertIs<TransactionsListUiState.Populated>(state)
        assertEquals(listOf("a", "b"), state.sections.single().items.map { it.id })
    }

    @Test
    fun `a query failure reaches Failed instead of throwing`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { error("boom") })

        advanceUntilIdle()

        assertEquals(TransactionsListUiState.Failed, vm.state.value)
    }

    @Test
    fun `retry re-runs the query and can recover Populated from Failed`() = runTest(dispatcher) {
        var shouldFail = true
        val vm = viewModel(loadTransactionsList = { if (shouldFail) error("boom") else listOf(item("a")) })
        advanceUntilIdle()
        assertEquals(TransactionsListUiState.Failed, vm.state.value)

        shouldFail = false
        vm.retry()
        advanceUntilIdle()

        assertIs<TransactionsListUiState.Populated>(vm.state.value)
    }

    @Test
    fun `a CancellationException is rethrown rather than swallowed into Failed`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { throw CancellationException("cancelled") })

        advanceUntilIdle()

        // The load coroutine was cancelled, not caught as a failure — state never leaves
        // Loading, unlike the ordinary-error case above which reaches Failed.
        assertEquals(TransactionsListUiState.Loading, vm.state.value)
    }

    @Test
    fun `the list is fetched exactly once at init and never again after typing a search query`() = runTest(dispatcher) {
        var fetchCount = 0
        val vm = viewModel(loadTransactionsList = {
            fetchCount++
            listOf(item("a", payee = "Café Central"), item("b", payee = "Otro"))
        })
        advanceUntilIdle()

        vm.onQueryChange("caf")
        vm.onQueryChange("cafe")
        vm.onQueryChange("")

        assertEquals(1, fetchCount)
    }

    @Test
    fun `search narrows the visible list by payee case-insensitively`() = runTest(dispatcher) {
        val vm = viewModel(
            loadTransactionsList = {
                listOf(item("a", payee = "Café Central"), item("b", payee = "Otro negocio"))
            },
        )
        advanceUntilIdle()

        vm.onQueryChange("café")

        val state = vm.state.value
        assertIs<TransactionsListUiState.Populated>(state)
        assertEquals(listOf("a"), state.sections.single().items.map { it.id })
    }

    @Test
    fun `search matches note as well as payee even when payee is null`() = runTest(dispatcher) {
        val vm = viewModel(
            loadTransactionsList = {
                listOf(item("a", payee = null, note = "Pago Netflix"), item("b", payee = "Otro"))
            },
        )
        advanceUntilIdle()

        vm.onQueryChange("netflix")

        val state = vm.state.value
        assertIs<TransactionsListUiState.Populated>(state)
        assertEquals(listOf("a"), state.sections.single().items.map { it.id })
    }

    @Test
    fun `a search matching nothing reaches EmptySearch carrying the typed query`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { listOf(item("a")) })
        advanceUntilIdle()

        vm.onQueryChange("zzz")

        assertEquals(
            TransactionsListUiState.EmptySearch("zzz", availableAccounts = listOf("Efectivo")),
            vm.state.value,
        )
    }

    @Test
    fun `clearing the query after EmptySearch restores the full Populated list`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionsList = { listOf(item("a"), item("b")) })
        advanceUntilIdle()
        vm.onQueryChange("zzz")
        assertIs<TransactionsListUiState.EmptySearch>(vm.state.value)

        vm.onQueryChange("")

        val state = vm.state.value
        assertIs<TransactionsListUiState.Populated>(state)
        assertEquals(listOf("a", "b"), state.sections.single().items.map { it.id })
    }
}
