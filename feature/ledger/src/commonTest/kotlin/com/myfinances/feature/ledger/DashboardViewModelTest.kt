package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.CategoryShare
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.DashboardSummary
import com.myfinances.reporting.domain.RecentEntry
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    // Standard, not Unconfined — same reasoning `OnboardingViewModelTest` documents:
    // Unconfined runs eagerly to the first suspension, which would make every
    // `advanceUntilIdle()` below load-bearing for nothing and hide a Loading-state
    // assertion that depends on the coroutine NOT having run yet.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val fixedToday = LocalDate(2026, 1, 15)
    private val usd = CurrencyCode("USD")

    private fun summary() = DashboardSummary(
        from = LocalDate(2026, 1, 1),
        to = fixedToday,
        reportingCurrency = usd,
        totalIncome = Money.zero(usd),
        totalExpenses = Money.zero(usd),
        netSavings = Money.zero(usd),
        accountBalances = emptyList(),
        totalBalance = Money(BigDecimal.parseString("1000"), usd),
        cashFlow = Money.zero(usd),
    )

    private fun emptyHome() = DashboardHome(
        summary = summary(),
        recentEntries = emptyList(),
        categoryShares = emptyList(),
        incomeShare = null,
        hasNoEntries = true,
    )

    private fun populatedHome() = DashboardHome(
        summary = summary(),
        recentEntries = listOf(
            RecentEntry(
                id = "e1",
                entryType = EntryType.EXPENSE,
                payee = "Almacén",
                categoryId = "cat-1",
                amount = Money(BigDecimal.parseString("-50"), usd),
                occurredAt = Instant.parse("2026-01-10T00:00:00Z"),
            ),
        ),
        categoryShares = listOf(
            CategoryShare(
                categoryId = "cat-1",
                categoryName = "Comida",
                amount = Money(BigDecimal.parseString("50"), usd),
                sharePercent = BigDecimal.parseString("100"),
            ),
        ),
        incomeShare = BigDecimal.parseString("0.3"),
        hasNoEntries = false,
    )

    private fun viewModel(
        loadDashboardHome: LoadDashboardHome,
        today: () -> LocalDate = { fixedToday },
    ) = DashboardViewModel(loadDashboardHome = loadDashboardHome, today = today)

    @Test
    fun `starts Loading before the query has a chance to resolve`() {
        val vm = viewModel(loadDashboardHome = { _, _ -> emptyHome() })

        assertEquals(DashboardUiState.Loading, vm.state.value)
    }

    @Test
    fun `an empty ledger reaches the Empty state once the query resolves`() = runTest(dispatcher) {
        val vm = viewModel(loadDashboardHome = { _, _ -> emptyHome() })

        advanceUntilIdle()

        assertEquals(DashboardUiState.Empty, vm.state.value)
    }

    @Test
    fun `a ledger with entries reaches Populated carrying the exact query result`() = runTest(dispatcher) {
        val home = populatedHome()
        val vm = viewModel(loadDashboardHome = { _, _ -> home })

        advanceUntilIdle()

        val state = vm.state.value
        assertIs<DashboardUiState.Populated>(state)
        assertEquals(home, state.home)
    }

    @Test
    fun `the query spans the first of the month through today not only today`() = runTest(dispatcher) {
        var capturedFrom: LocalDate? = null
        var capturedTo: LocalDate? = null
        viewModel(loadDashboardHome = { from, to ->
            capturedFrom = from
            capturedTo = to
            emptyHome()
        })

        advanceUntilIdle()

        assertEquals(LocalDate(2026, 1, 1), capturedFrom)
        assertEquals(fixedToday, capturedTo)
    }

    @Test
    fun `a query failure reaches Failed instead of throwing`() = runTest(dispatcher) {
        val vm = viewModel(loadDashboardHome = { _, _ -> error("boom") })

        advanceUntilIdle()

        assertEquals(DashboardUiState.Failed, vm.state.value)
    }

    @Test
    fun `retry re-runs the query and can recover Populated from Failed`() = runTest(dispatcher) {
        var shouldFail = true
        val home = populatedHome()
        val vm = viewModel(loadDashboardHome = { _, _ -> if (shouldFail) error("boom") else home })
        advanceUntilIdle()
        assertEquals(DashboardUiState.Failed, vm.state.value)

        shouldFail = false
        vm.retry()
        advanceUntilIdle()

        assertEquals(DashboardUiState.Populated(home), vm.state.value)
    }

    @Test
    fun `a CancellationException is rethrown rather than swallowed into Failed`() = runTest(dispatcher) {
        val vm = viewModel(loadDashboardHome = { _, _ -> throw CancellationException("cancelled") })

        advanceUntilIdle()

        // The load coroutine was cancelled, not caught as a failure — state
        // never leaves Loading, unlike the ordinary-error case above which
        // reaches Failed.
        assertEquals(DashboardUiState.Loading, vm.state.value)
    }
}
