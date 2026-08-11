package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.TransactionAccounts
import com.myfinances.reporting.domain.TransactionCategorization
import com.myfinances.reporting.domain.TransactionDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionDetailViewModelTest {

    // Standard, not Unconfined — same reasoning `TransactionsListViewModelTest` documents:
    // Unconfined runs eagerly to the first suspension, which would make every
    // `advanceUntilIdle()` below load-bearing for nothing and hide the Loading-state
    // assertions this test depends on.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val usd = CurrencyCode("USD")

    private fun detail(id: String = "e1") = TransactionDetail(
        id = id,
        entryType = EntryType.EXPENSE,
        payee = "Café Central",
        note = null,
        amount = Money(BigDecimal.parseString("-10"), usd),
        occurredAt = Instant.parse("2026-03-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-03-05T00:00:00Z"),
        archivedAt = null,
        accounts = TransactionAccounts.Single(name = "Efectivo", isArchived = false),
        categorization = TransactionCategorization.Uncategorized,
        tags = emptyList(),
        debtInfo = null,
        reconciliationStatus = ReconciliationStatus.UNRECONCILED,
    )

    private fun viewModel(
        entryId: String = "e1",
        loadTransactionDetail: LoadTransactionDetail,
    ) = TransactionDetailViewModel(entryId = entryId, loadTransactionDetail = loadTransactionDetail)

    @Test
    fun `starts Loading before the query has a chance to resolve`() {
        val vm = viewModel(loadTransactionDetail = { detail() })

        assertEquals(TransactionDetailUiState.Loading, vm.state.value)
    }

    @Test
    fun `a resolved detail reaches Populated carrying that exact detail`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionDetail = { detail(id = "e1") })

        advanceUntilIdle()

        val state = vm.state.value
        assertIs<TransactionDetailUiState.Populated>(state)
        assertEquals("e1", state.detail.id)
    }

    @Test
    fun `a null result reaches Failed rather than an empty Populated`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionDetail = { null })

        advanceUntilIdle()

        assertEquals(TransactionDetailUiState.Failed, vm.state.value)
    }

    @Test
    fun `a thrown error reaches Failed instead of propagating`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionDetail = { error("boom") })

        advanceUntilIdle()

        assertEquals(TransactionDetailUiState.Failed, vm.state.value)
    }

    @Test
    fun `a CancellationException is rethrown rather than swallowed into Failed`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionDetail = { throw CancellationException("cancelled") })

        advanceUntilIdle()

        // The load coroutine was cancelled, not caught as a failure — state never leaves
        // Loading, unlike the ordinary-error and not-found cases above which reach Failed.
        assertEquals(TransactionDetailUiState.Loading, vm.state.value)
    }

    @Test
    fun `retry transitions through Loading again and can recover Populated from Failed`() = runTest(dispatcher) {
        var callCount = 0
        val vm = viewModel(
            loadTransactionDetail = {
                callCount++
                if (callCount == 1) null else detail()
            },
        )
        advanceUntilIdle()
        assertEquals(TransactionDetailUiState.Failed, vm.state.value)

        vm.retry()

        // Set synchronously by `retry()` itself, before the re-fetch coroutine has a chance to
        // run — proves the state machine passes back through Loading rather than jumping
        // straight from Failed to Populated.
        assertEquals(TransactionDetailUiState.Loading, vm.state.value)

        advanceUntilIdle()

        assertIs<TransactionDetailUiState.Populated>(vm.state.value)
        assertEquals(2, callCount)
    }
}
