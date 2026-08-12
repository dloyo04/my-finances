package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.usecase.EditTransactionUseCase
import com.myfinances.ledger.usecase.EditTransferRequest
import com.myfinances.ledger.usecase.EditTransferResult
import com.myfinances.money.CurrencyCode
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption
import com.myfinances.reporting.domain.TransactionEditForm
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EditTransactionViewModelTest {

    // Standard, not Unconfined — same reasoning `TransactionDetailViewModelTest` documents:
    // Unconfined would resolve every load before an assertion on the Loading state below
    // could observe it.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val usd = CurrencyCode("USD")
    private val occurredAt = Instant.parse("2026-03-05T00:00:00Z")

    private fun expenseEntry(id: String = "e1", note: String? = null) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "post-1", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-20.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
        categoryId = "cat-1",
        note = note,
    )

    private fun transferEntry(id: String = "t1") = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(id = "post-src", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-50.00"), currency = usd),
            Posting(id = "post-dst", ledgerEntryId = id, accountId = "acc-2", amount = BigDecimal.parseString("50.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    private val accounts = listOf(
        AccountOption(id = "acc-1", name = "Efectivo", currency = usd, isArchived = false),
        AccountOption(id = "acc-2", name = "Banco", currency = usd, isArchived = false),
    )
    private val categories = listOf(
        CategoryOption(id = "cat-1", name = "Comida", icon = null, isArchived = false),
    )

    private fun editForm(entry: LedgerEntry) = TransactionEditForm(entry = entry, accounts = accounts, categories = categories)

    private fun viewModel(
        entryId: String = "e1",
        loadTransactionEditForm: LoadTransactionEditForm,
        saveTransactionEdit: SaveTransactionEdit = { EditTransactionUseCase.Result.Updated },
        saveTransferEdit: SaveTransferEdit = { EditTransferResult.Updated },
    ) = EditTransactionViewModel(
        entryId = entryId,
        loadTransactionEditForm = loadTransactionEditForm,
        saveTransactionEdit = saveTransactionEdit,
        saveTransferEdit = saveTransferEdit,
    )

    @Test
    fun `starts Loading before the query has a chance to resolve`() {
        val vm = viewModel(loadTransactionEditForm = { editForm(expenseEntry()) })

        assertEquals(EditTransactionUiState.Loading, vm.state.value)
    }

    @Test
    fun `a resolved form reaches Editing carrying the entry's fields`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionEditForm = { editForm(expenseEntry()) })

        advanceUntilIdle()

        val state = vm.state.value
        assertIs<EditTransactionUiState.Editing>(state)
        assertEquals(EntryType.EXPENSE, state.entryType)
        assertEquals("acc-1", state.form.accountId)
        assertEquals("cat-1", state.form.categoryId)
        assertEquals(accounts, state.accounts)
        assertEquals(categories, state.categories)
        assertEquals(state.original, state.form)
        assertFalse(state.isDirty)
        assertTrue(state.validation.isValid)
    }

    @Test
    fun `a null result reaches Failed rather than an empty Editing`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionEditForm = { null })

        advanceUntilIdle()

        assertEquals(EditTransactionUiState.Failed, vm.state.value)
    }

    @Test
    fun `a thrown error reaches Failed instead of propagating`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionEditForm = { error("boom") })

        advanceUntilIdle()

        assertEquals(EditTransactionUiState.Failed, vm.state.value)
    }

    @Test
    fun `a CancellationException during load is rethrown rather than swallowed into Failed`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionEditForm = { throw CancellationException("cancelled") })

        advanceUntilIdle()

        assertEquals(EditTransactionUiState.Loading, vm.state.value)
    }

    @Test
    fun `retry transitions through Loading again and can recover Editing from Failed`() = runTest(dispatcher) {
        var callCount = 0
        val vm = viewModel(
            loadTransactionEditForm = {
                callCount++
                if (callCount == 1) null else editForm(expenseEntry())
            },
        )
        advanceUntilIdle()
        assertEquals(EditTransactionUiState.Failed, vm.state.value)

        vm.retry()

        assertEquals(EditTransactionUiState.Loading, vm.state.value)

        advanceUntilIdle()

        assertIs<EditTransactionUiState.Editing>(vm.state.value)
        assertEquals(2, callCount)
    }

    @Test
    fun `updating the amount text changes the form without touching the original`() = runTest(dispatcher) {
        val vm = viewModel(loadTransactionEditForm = { editForm(expenseEntry()) })
        advanceUntilIdle()

        vm.updateAmountText("35.00")

        val state = vm.state.value
        assertIs<EditTransactionUiState.Editing>(state)
        assertEquals("35.00", state.form.amountText)
        assertEquals("20", state.original.amountText)
        assertTrue(state.isDirty)
    }

    @Test
    fun `an invalid amount blocks save without invoking either use case`() = runTest(dispatcher) {
        var transactionCalls = 0
        var transferCalls = 0
        val vm = viewModel(
            loadTransactionEditForm = { editForm(expenseEntry()) },
            saveTransactionEdit = { transactionCalls++; EditTransactionUseCase.Result.Updated },
            saveTransferEdit = { transferCalls++; EditTransferResult.Updated },
        )
        advanceUntilIdle()

        vm.updateAmountText("abc")
        val invalidState = vm.state.value
        assertIs<EditTransactionUiState.Editing>(invalidState)
        assertFalse(invalidState.validation.isValid)

        vm.save()
        advanceUntilIdle()

        assertEquals(0, transactionCalls)
        assertEquals(0, transferCalls)
        assertIs<EditTransactionUiState.Editing>(vm.state.value)
    }

    @Test
    fun `saving a valid non-transfer entry routes through the transaction edit use case and reaches Saved`() = runTest(dispatcher) {
        var receivedEntry: LedgerEntry? = null
        val vm = viewModel(
            loadTransactionEditForm = { editForm(expenseEntry()) },
            saveTransactionEdit = { entry -> receivedEntry = entry; EditTransactionUseCase.Result.Updated },
            saveTransferEdit = { error("must not be called for a non-transfer entry") },
        )
        advanceUntilIdle()

        vm.save()
        advanceUntilIdle()

        assertEquals(EditTransactionUiState.Saved, vm.state.value)
        assertEquals("e1", receivedEntry?.id)
        assertEquals(EntryType.EXPENSE, receivedEntry?.entryType)
    }

    @Test
    fun `saving a valid transfer entry routes through the transfer edit use case and reaches Saved`() = runTest(dispatcher) {
        var receivedRequest: EditTransferRequest? = null
        val vm = viewModel(
            entryId = "t1",
            loadTransactionEditForm = { editForm(transferEntry()) },
            saveTransactionEdit = { error("must not be called for a transfer entry") },
            saveTransferEdit = { request -> receivedRequest = request; EditTransferResult.Updated },
        )
        advanceUntilIdle()

        vm.save()
        advanceUntilIdle()

        assertEquals(EditTransactionUiState.Saved, vm.state.value)
        assertEquals("t1", receivedRequest?.entryId)
    }

    @Test
    fun `each EditTransactionUseCase failure result surfaces as its own SaveError`() = runTest(dispatcher) {
        val cases = mapOf(
            EditTransactionUseCase.Result.CannotEditReconciliationAdjustment to SaveError.CannotEditReconciliationAdjustment,
            EditTransactionUseCase.Result.NotFound to SaveError.EntryNotFound,
            EditTransactionUseCase.Result.CannotChangeEntryType to SaveError.CannotChangeEntryType,
            EditTransactionUseCase.Result.CannotEditArchivedEntry to SaveError.CannotEditArchivedEntry,
        )

        for ((useCaseResult, expectedError) in cases) {
            val vm = viewModel(
                loadTransactionEditForm = { editForm(expenseEntry()) },
                saveTransactionEdit = { useCaseResult },
            )
            advanceUntilIdle()

            vm.save()
            advanceUntilIdle()

            val state = vm.state.value
            assertIs<EditTransactionUiState.Editing>(state, "expected Editing for $useCaseResult")
            assertEquals(expectedError, state.saveError, "expected $expectedError for $useCaseResult")
            assertFalse(state.isSaving)
        }
    }

    @Test
    fun `each EditTransferResult failure result surfaces as its own SaveError`() = runTest(dispatcher) {
        val cases = mapOf(
            EditTransferResult.NotFound to SaveError.EntryNotFound,
            EditTransferResult.NotATransfer to SaveError.NotATransfer,
            EditTransferResult.CannotEditArchivedEntry to SaveError.CannotEditArchivedEntry,
            EditTransferResult.InvalidAmount to SaveError.InvalidAmount,
            EditTransferResult.MissingConversionInfo to SaveError.MissingConversionInfo,
        )

        for ((useCaseResult, expectedError) in cases) {
            val vm = viewModel(
                entryId = "t1",
                loadTransactionEditForm = { editForm(transferEntry()) },
                saveTransferEdit = { useCaseResult },
            )
            advanceUntilIdle()

            vm.save()
            advanceUntilIdle()

            val state = vm.state.value
            assertIs<EditTransactionUiState.Editing>(state, "expected Editing for $useCaseResult")
            assertEquals(expectedError, state.saveError, "expected $expectedError for $useCaseResult")
            assertFalse(state.isSaving)
        }
    }

    @Test
    fun `a CancellationException during save is rethrown rather than swallowed into an error state`() = runTest(dispatcher) {
        val vm = viewModel(
            loadTransactionEditForm = { editForm(expenseEntry()) },
            saveTransactionEdit = { throw CancellationException("cancelled") },
        )
        advanceUntilIdle()

        vm.save()
        advanceUntilIdle()

        val state = vm.state.value
        assertIs<EditTransactionUiState.Editing>(state)
        assertNull(state.saveError)
    }

    @Test
    fun `a thrown error during save clears isSaving and reports a save error`() = runTest(dispatcher) {
        val vm = viewModel(
            loadTransactionEditForm = { editForm(expenseEntry()) },
            saveTransactionEdit = { error("boom") },
        )
        advanceUntilIdle()

        vm.save()
        advanceUntilIdle()

        val state = vm.state.value
        assertIs<EditTransactionUiState.Editing>(state)
        assertFalse(state.isSaving)
        assertEquals(SaveError.FormInvalid, state.saveError)
    }
}
