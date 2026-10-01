package com.myfinances.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.reporting.domain.EntrySourceOption
import com.myfinances.ui.keypad.KeypadKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AddEntryViewModelTest {

    // Standard, not Unconfined: Unconfined would resolve the options load before a test could
    // type a key while it is still pending, which is exactly the race this form has to survive.
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val usd = CurrencyCode("USD")
    private val jpy = CurrencyCode("JPY")
    private val now = Instant.parse("2025-07-02T15:00:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private fun account(id: String, currency: CurrencyCode, isArchived: Boolean = false) = EntryAccountOption(
        id = id,
        name = id,
        currency = currency,
        balance = Money.zero(currency),
        isArchived = isArchived,
    )

    private fun category(id: String, kind: CategoryKind) = EntryCategoryOption(
        id = id,
        name = id,
        parentName = null,
        kind = kind,
        icon = null,
        color = null,
        isArchived = false,
    )

    private val form = EntryForm(
        entry = null,
        accounts = listOf(account("acc-old", usd, isArchived = true), account("acc-usd", usd), account("acc-jpy", jpy)),
        categories = listOf(
            category("cat-food", CategoryKind.EXPENSE),
            category("cat-salary", CategoryKind.INCOME),
            category("cat-both", CategoryKind.BOTH),
        ),
        sources = listOf(EntrySourceOption(id = "src-shop", name = "shop", isSeparateContext = true, isArchived = false)),
    )

    private val saved = mutableListOf<LedgerEntry>()
    private var idCounter = 0

    private fun viewModel(
        loadEntryForm: LoadEntryForm = { form },
        saveNewTransaction: SaveNewTransaction = { saved += it },
    ) = AddEntryViewModel(
        mode = AddEntryMode.Create,
        loadEntryForm = loadEntryForm,
        saveNewTransaction = saveNewTransaction,
        clock = clock,
        timeZone = TimeZone.UTC,
        newId = { "id-${++idCounter}" },
    )

    private fun AddEntryViewModel.editing(): AddEntryUiState.Editing {
        val state = this.state.value
        assertIs<AddEntryUiState.Editing>(state)
        return state
    }

    private fun AddEntryViewModel.type(text: String) {
        for (char in text) {
            onKey(if (char == '.') KeypadKey.Decimal else KeypadKey.Digit(char.digitToInt()))
        }
    }

    /** A view model whose options have landed and whose amount reads [amount]. */
    private fun TestScope.readyViewModel(amount: String = "12.50", save: SaveNewTransaction = { saved += it }): AddEntryViewModel {
        val vm = viewModel(saveNewTransaction = save)
        advanceUntilIdle()
        vm.type(amount)
        return vm
    }

    @Test
    fun `create starts in editing as an empty expense dated now before the options land`() {
        val vm = viewModel()

        val state = vm.editing()
        assertEquals(AddEntryMode.Create, state.mode)
        assertEquals(EntryKind.EXPENSE, state.type)
        assertEquals("", state.draft.amountText)
        assertEquals(now, state.draft.occurredAt)
        assertNull(state.draft.accountId)
        assertTrue(state.options.accounts.isEmpty())
        assertFalse(state.validation.isValid)
    }

    @Test
    fun `the first active account is selected once the options land`() = runTest(dispatcher) {
        val vm = viewModel()

        advanceUntilIdle()

        val state = vm.editing()
        assertEquals("acc-usd", state.draft.accountId)
        assertEquals(form, state.options)
        assertNull(state.validation.accountProblem)
    }

    @Test
    fun `an amount typed before the options land survives their arrival`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.type("12.5")
        advanceUntilIdle()

        val state = vm.editing()
        assertEquals("12.5", state.draft.amountText)
        assertEquals("acc-usd", state.draft.accountId)
        assertTrue(state.validation.isValid)
    }

    @Test
    fun `an account chosen before the options land is not replaced by the default`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.updateAccount("acc-jpy")
        advanceUntilIdle()

        assertEquals("acc-jpy", vm.editing().draft.accountId)
    }

    @Test
    fun `keys honour the decimal places of the selected account`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.type("3.259")
        assertEquals("3.25", vm.editing().draft.amountText)

        // Three backspaces leave "3"; a yen account then refuses the point but takes the digits.
        vm.updateAccount("acc-jpy")
        repeat(3) { vm.onKey(KeypadKey.Backspace) }
        vm.type("500.")
        assertEquals("3500", vm.editing().draft.amountText)
    }

    @Test
    fun `switching the type keeps the amount and changes the type`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "25")

        vm.updateType(EntryKind.INCOME)

        val state = vm.editing()
        assertEquals(EntryKind.INCOME, state.type)
        assertEquals("25", state.draft.amountText)
    }

    @Test
    fun `switching the type drops a category that does not fit it`() = runTest(dispatcher) {
        val vm = readyViewModel()
        vm.updateCategory("cat-food")

        vm.updateType(EntryKind.INCOME)

        assertNull(vm.editing().draft.categoryId)
    }

    @Test
    fun `switching the type keeps a category that fits the new type`() = runTest(dispatcher) {
        val vm = readyViewModel()
        vm.updateType(EntryKind.INCOME)
        vm.updateCategory("cat-salary")
        vm.updateType(EntryKind.INCOME)
        assertEquals("cat-salary", vm.editing().draft.categoryId)

        vm.updateType(EntryKind.EXPENSE)
        assertNull(vm.editing().draft.categoryId)
        vm.updateCategory("cat-food")
        vm.updateType(EntryKind.EXPENSE)
        assertEquals("cat-food", vm.editing().draft.categoryId)
    }

    @Test
    fun `switching the type keeps a category that fits both`() = runTest(dispatcher) {
        val vm = readyViewModel()
        vm.updateCategory("cat-both")

        vm.updateType(EntryKind.INCOME)

        assertEquals("cat-both", vm.editing().draft.categoryId)
    }

    @Test
    fun `a valid expense is saved once as a negative posting and the form reaches Saved`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "12.50")
        vm.updateCategory("cat-food")
        vm.updateSource("src-shop")
        vm.updatePayee("  Kiosko ")
        vm.updateNote("cafe")

        vm.save()
        advanceUntilIdle()

        assertEquals(AddEntryUiState.Saved, vm.state.value)
        val entry = saved.single()
        assertEquals("id-1", entry.id)
        assertEquals(EntryType.EXPENSE, entry.entryType)
        assertEquals("cat-food", entry.categoryId)
        assertEquals("src-shop", entry.incomeSourceId)
        assertEquals("Kiosko", entry.payee)
        assertEquals("cafe", entry.note)
        assertEquals(now, entry.occurredAt)
        assertEquals(now, entry.recordedAt)
        val posting = entry.postings.single()
        assertEquals("id-2", posting.id)
        assertEquals(entry.id, posting.ledgerEntryId)
        assertEquals("acc-usd", posting.accountId)
        assertEquals(usd, posting.currency)
        assertEquals(0, BigDecimal.parseString("-12.50").compareTo(posting.amount))
    }

    @Test
    fun `an income saves uncategorised as a positive posting`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "100")
        vm.updateType(EntryKind.INCOME)

        vm.save()
        advanceUntilIdle()

        val entry = saved.single()
        assertEquals(EntryType.INCOME, entry.entryType)
        assertNull(entry.categoryId)
        assertEquals(0, BigDecimal.parseString("100").compareTo(entry.postings.single().amount))
    }

    @Test
    fun `blank payee and note are persisted as absent`() = runTest(dispatcher) {
        val vm = readyViewModel()
        vm.updatePayee("   ")
        vm.updateNote("")

        vm.save()
        advanceUntilIdle()

        val entry = saved.single()
        assertNull(entry.payee)
        assertNull(entry.note)
    }

    @Test
    fun `a second tap while the save is running does not store a second entry`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val vm = readyViewModel(save = {
            calls++
            gate.await()
        })

        vm.save()
        vm.save()
        advanceUntilIdle()
        assertEquals(1, calls)
        assertTrue(vm.editing().isSaving)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, calls)
        assertEquals(AddEntryUiState.Saved, vm.state.value)
    }

    @Test
    fun `save and add another while a save is running does not store a second entry`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val vm = readyViewModel(save = {
            calls++
            gate.await()
        })

        vm.save()
        advanceUntilIdle()
        vm.saveAndAddAnother()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, calls)
    }

    @Test
    fun `typing is ignored while the save is running so the form matches what was stored`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val vm = readyViewModel(amount = "12", save = { gate.await() })
        vm.save()
        advanceUntilIdle()

        vm.onKey(KeypadKey.Digit(5))
        vm.updateNote("changed")

        assertEquals("12", vm.editing().draft.amountText)
        assertEquals("", vm.editing().draft.note)
        gate.complete(Unit)
    }

    @Test
    fun `a zero amount is not saved and the reason is kept`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "0.")

        vm.save()
        advanceUntilIdle()

        assertTrue(saved.isEmpty())
        val state = vm.editing()
        assertEquals(EntryAmountProblem.NotPositive, state.validation.amountProblem)
        assertFalse(state.isSaving)
        // Refused up front, not attempted and failed: no save error either.
        assertNull(state.saveError)
    }

    @Test
    fun `a date after today is not saved`() = runTest(dispatcher) {
        val vm = readyViewModel()

        vm.updateDate(Instant.parse("2025-07-03T00:00:00Z"))
        vm.save()
        advanceUntilIdle()

        assertTrue(saved.isEmpty())
        assertEquals(EntryDateProblem.InTheFuture, vm.editing().validation.dateProblem)
    }

    @Test
    fun `a past date is saved as chosen`() = runTest(dispatcher) {
        val vm = readyViewModel()
        val thirtyJune = Instant.parse("2025-06-30T00:00:00Z")

        vm.updateDate(thirtyJune)
        vm.save()
        advanceUntilIdle()

        assertEquals(thirtyJune, saved.single().occurredAt)
    }

    @Test
    fun `changing to an account with fewer decimals blocks the save and keeps the amount`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "3.25")

        vm.updateAccount("acc-jpy")
        vm.save()
        advanceUntilIdle()

        assertTrue(saved.isEmpty())
        val state = vm.editing()
        assertEquals("3.25", state.draft.amountText)
        assertEquals(EntryAmountProblem.TooPrecise(maxDecimals = 0), state.validation.amountProblem)
    }

    @Test
    fun `a failed write keeps every value and reports a reason`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "12.50", save = { error("disk full") })
        vm.updateCategory("cat-food")
        vm.updatePayee("Kiosko")
        val before = vm.editing().draft

        vm.save()
        advanceUntilIdle()

        val state = vm.editing()
        assertEquals(AddEntrySaveError.Unexpected, state.saveError)
        assertFalse(state.isSaving)
        assertEquals(before, state.draft)
    }

    @Test
    fun `editing after a failed save clears the reason`() = runTest(dispatcher) {
        val vm = readyViewModel(save = { error("disk full") })
        vm.save()
        advanceUntilIdle()

        vm.onKey(KeypadKey.Digit(1))

        assertNull(vm.editing().saveError)
    }

    @Test
    fun `a retry after a failed write reuses the same ids`() = runTest(dispatcher) {
        var attempts = 0
        val attempted = mutableListOf<LedgerEntry>()
        val vm = readyViewModel(save = {
            attempted += it
            attempts++
            if (attempts == 1) error("connection lost")
        })

        vm.save()
        advanceUntilIdle()
        vm.save()
        advanceUntilIdle()

        assertEquals(AddEntryUiState.Saved, vm.state.value)
        assertEquals(2, attempted.size)
        assertEquals(attempted[0].id, attempted[1].id)
        assertEquals(attempted[0].postings.single().id, attempted[1].postings.single().id)
        assertEquals(2, idCounter)
    }

    @Test
    fun `a cancelled save is not reported as a failure`() = runTest(dispatcher) {
        val vm = readyViewModel(save = { throw CancellationException("cancelled") })

        vm.save()
        advanceUntilIdle()

        val state = vm.state.value
        assertIs<AddEntryUiState.Editing>(state)
        assertNull(state.saveError)
    }

    @Test
    fun `save and add another keeps type account and date and clears the rest`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "12")
        val thirtyJune = Instant.parse("2025-06-30T00:00:00Z")
        vm.updateType(EntryKind.INCOME)
        vm.updateAccount("acc-jpy")
        vm.updateDate(thirtyJune)
        vm.updateCategory("cat-salary")
        vm.updateSource("src-shop")
        vm.updatePayee("Cliente")
        vm.updateNote("junio")

        vm.saveAndAddAnother()
        advanceUntilIdle()

        assertEquals(1, saved.size)
        val state = vm.editing()
        assertEquals(EntryKind.INCOME, state.type)
        assertEquals("acc-jpy", state.draft.accountId)
        assertEquals(thirtyJune, state.draft.occurredAt)
        assertEquals("", state.draft.amountText)
        assertNull(state.draft.categoryId)
        assertNull(state.draft.sourceId)
        assertEquals("", state.draft.payee)
        assertEquals("", state.draft.note)
        assertFalse(state.isSaving)
        assertNull(state.saveError)
    }

    @Test
    fun `the entry saved after save and add another gets new ids`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "12")
        vm.saveAndAddAnother()
        advanceUntilIdle()

        vm.type("7")
        vm.save()
        advanceUntilIdle()

        assertEquals(2, saved.size)
        assertNotEquals(saved[0].id, saved[1].id)
        assertNotEquals(saved[0].postings.single().id, saved[1].postings.single().id)
        assertEquals(AddEntryUiState.Saved, vm.state.value)
    }

    @Test
    fun `a failed save and add another keeps the form as it was`() = runTest(dispatcher) {
        val vm = readyViewModel(amount = "12", save = { error("disk full") })
        vm.updatePayee("Kiosko")
        val before = vm.editing().draft

        vm.saveAndAddAnother()
        advanceUntilIdle()

        val state = vm.editing()
        assertEquals(before, state.draft)
        assertEquals(AddEntrySaveError.Unexpected, state.saveError)
    }

    @Test
    fun `a failed options load reaches Failed and a retry recovers the form`() = runTest(dispatcher) {
        var calls = 0
        val vm = viewModel(loadEntryForm = {
            calls++
            if (calls == 1) error("database locked") else form
        })
        advanceUntilIdle()
        assertEquals(AddEntryUiState.Failed, vm.state.value)

        vm.retry()
        advanceUntilIdle()

        assertEquals(form, vm.editing().options)
        assertEquals("acc-usd", vm.editing().draft.accountId)
    }

    @Test
    fun `a cancelled options load is not reported as Failed`() = runTest(dispatcher) {
        val vm = viewModel(loadEntryForm = { throw CancellationException("cancelled") })

        advanceUntilIdle()

        assertIs<AddEntryUiState.Editing>(vm.state.value)
    }

    @Test
    fun `today on the state is the clock day in the user time zone`() {
        val vm = viewModel()

        assertEquals(LocalDate(2025, 7, 2), vm.editing().today)
    }

    @Test
    fun `today moves to the next day for a time zone already past midnight`() {
        // 15:00 UTC is already 03:00 the next day in Auckland: "today" is the user's day, not UTC's.
        val vm = AddEntryViewModel(
            mode = AddEntryMode.Create,
            loadEntryForm = { form },
            saveNewTransaction = { saved += it },
            clock = clock,
            timeZone = TimeZone.of("Pacific/Auckland"),
            newId = { "id-${++idCounter}" },
        )

        assertEquals(LocalDate(2025, 7, 3), vm.editing().today)
    }

    @Test
    fun `today is refreshed by the next change after midnight passes`() = runTest(dispatcher) {
        var current = Instant.parse("2025-07-02T23:59:00Z")
        val vm = AddEntryViewModel(
            mode = AddEntryMode.Create,
            loadEntryForm = { form },
            saveNewTransaction = { saved += it },
            clock = object : Clock {
                override fun now(): Instant = current
            },
            timeZone = TimeZone.UTC,
            newId = { "id-${++idCounter}" },
        )
        advanceUntilIdle()
        assertEquals(LocalDate(2025, 7, 2), vm.editing().today)

        current = Instant.parse("2025-07-03T00:01:00Z")
        vm.onKey(KeypadKey.Digit(5))

        assertEquals(LocalDate(2025, 7, 3), vm.editing().today)
    }

    @Test
    fun `the form ignores input once it has been saved`() = runTest(dispatcher) {
        val vm = readyViewModel()
        vm.save()
        advanceUntilIdle()

        vm.onKey(KeypadKey.Digit(1))
        vm.updateType(EntryKind.INCOME)

        assertEquals(AddEntryUiState.Saved, vm.state.value)
    }
}
