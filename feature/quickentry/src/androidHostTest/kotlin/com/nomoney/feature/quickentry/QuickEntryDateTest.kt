package com.nomoney.feature.quickentry

import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.categorization.domain.CategoryTreeService
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.SourceOfEntry
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.CreateTransferUseCase
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.ingestion.domain.DraftCandidate
import com.nomoney.ingestion.domain.DraftContext
import com.nomoney.ingestion.domain.ExtractionInput
import com.nomoney.ingestion.domain.LocalFinancialModel
import com.nomoney.ingestion.domain.LocalModelId
import com.nomoney.ingestion.domain.MovementKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuickEntryDateTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = TimeZone.currentSystemDefault()
    private var now = LocalDateTime(2024, 1, 10, 23, 59).toInstant(zone)
    private val clock = object : Clock { override fun now(): Instant = now }
    private val currency = CurrencyCode("USD")
    private val accounts = listOf("one", "two").map {
        Account(it, it, AccountType.CASH, currency, Money.zero(currency), LocalDate(2020, 1, 1))
    }
    private val accountRepository = object : AccountRepository {
        override suspend fun create(account: Account) = error("unexpected")
        override suspend fun archive(id: String) = error("unexpected")
        override fun getActive() = flowOf(accounts)
        override fun getAll() = flowOf(accounts)
        override suspend fun update(account: Account) = error("unexpected")
        override suspend fun getById(id: String) = accounts.firstOrNull { it.id == id }
    }
    private val entries = mutableListOf<LedgerEntry>()
    private val ledger = object : LedgerEntryRepository {
        override suspend fun saveEntry(entry: LedgerEntry) { entries += entry }
        override suspend fun update(entry: LedgerEntry) = error("unexpected")
        override suspend fun softDelete(id: String) = error("unexpected")
        override suspend fun getById(id: String) = entries.firstOrNull { it.id == id }
        override fun getByAccount(accountId: String) = flowOf(entries.toList())
        override fun getAll() = flowOf(entries.toList())
        override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String) = false
    }
    private val food = Category("food", "Comida", kind = CategoryKind.EXPENSE)
    private val categories = object : CategoryRepository {
        override suspend fun create(category: Category) = error("unexpected")
        override suspend fun createAll(categories: List<Category>) = error("unexpected")
        override suspend fun update(category: Category) = error("unexpected")
        override suspend fun archive(id: String) = error("unexpected")
        override suspend fun getById(id: String): Category? = food.takeIf { it.id == id }
        override fun getActive() = flowOf(listOf(food))
        override fun getAll() = getActive()
    }
    private val quotes = object : ExchangeRateQuoteRepository {
        override suspend fun upsert(quote: ExchangeRateQuote) = error("unexpected")
        override fun getQuotesForSource(sourceId: String) = flowOf(emptyList<ExchangeRateQuote>())
        override fun getAllQuotes() = flowOf(emptyList<ExchangeRateQuote>())
    }

    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    private fun viewModel(
        profile: String? = null,
        localModel: LocalFinancialModel? = null,
    ) = QuickEntryViewModel(
        accountRepository, ledger, categories, quotes, ActiveProfileConfig(profile),
        CreateTransactionUseCase(ledger), CreateTransferUseCase(ledger),
        CreateCategoryUseCase(categories, CategoryTreeService()), clock,
        localModel = localModel,
        historyDispatcher = dispatcher,
    )

    @Test fun `local model category suggestion waits for typing pause and survives OOM`() = runTest(dispatcher) {
        var calls = 0
        val crashingModel = object : LocalFinancialModel {
            override val id = LocalModelId.GEMMA_4_E2B
            override suspend fun extract(input: ExtractionInput, context: DraftContext): DraftCandidate? = null
            override suspend fun suggestCategories(description: String, kind: MovementKind, context: DraftContext): List<String> {
                calls++
                throw OutOfMemoryError("simulated native oom")
            }
            override suspend fun release() = Unit
        }
        val vm = viewModel(Profile.DEFAULT_PROFILE_ID, localModel = crashingModel)
        advanceUntilIdle()
        vm.setNote("almuerzo ejecutivo")
        advanceTimeBy(600)
        assertEquals(0, calls)
        advanceTimeBy(700)
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(emptyList(), vm.state.value.suggestedCategoryIds)
        assertEquals(false, vm.state.value.isSuggestingCategories)
    }

    @Test fun expenseKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.EXPENSE, EntryType.EXPENSE)
    @Test fun incomeKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.INCOME, EntryType.INCOME)
    @Test fun transferKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.TRANSFER, EntryType.TRANSFER)

    @Test fun `review never defaults to another account or category`() = runTest(dispatcher) {
        val vm = viewModel(Profile.DEFAULT_PROFILE_ID)
        advanceUntilIdle()
        vm.applyPrefill(QuickEntryPrefill(amount = "12.50", note = "café",
            review = QuickEntryReview("voice-1", Profile.DEFAULT_PROFILE_ID, null, LocalDate(2024, 1, 10), "USD", false)))
        advanceUntilIdle()
        assertNull(vm.state.value.selectedAccountId)
        assertNull(vm.state.value.selectedCategoryId)
        vm.save { error("no account") }
        advanceUntilIdle()
        assertTrue(entries.isEmpty())
        vm.selectAccount("one")
        vm.save { error("no category") }
        advanceUntilIdle()
        assertTrue(entries.isEmpty())
    }

    @Test fun `statement review saves exactly once using the original source account and date`() = runTest(dispatcher) {
        val vm = viewModel(Profile.DEFAULT_PROFILE_ID)
        advanceUntilIdle()
        val prefill = QuickEntryPrefill(amount = "12.50", note = "café", review = QuickEntryReview(
            "statement-1", Profile.DEFAULT_PROFILE_ID, "one", LocalDate(2024, 1, 1), "USD", true))
        vm.applyPrefill(prefill)
        advanceUntilIdle()
        vm.selectAccount("two")
        vm.selectCategory("food")
        var saved = false
        vm.save { saved = true }
        advanceUntilIdle()
        assertTrue(saved)
        val row = entries.single()
        assertEquals("one", row.postings.single().accountId)
        assertEquals(SourceOfEntry.IMPORT, row.sourceOfEntry)
        assertEquals("ingestion-statement-1", row.id)
        assertEquals(LocalDate(2024, 1, 1), row.occurredAt.toLocalDateTime(zone).date)
        vm.applyPrefill(prefill)
        vm.selectCategory("food")
        vm.save {}
        advanceUntilIdle()
        assertEquals(1, entries.size)
    }

    @Test fun `history suggests but never selects a category for a new review`() = runTest(dispatcher) {
        entries += LedgerEntry("historic", EntryType.EXPENSE,
            listOf(Posting("posting", "historic", "one", BigDecimal.parseString("-5"), currency)),
            now, now, note = "Café", categoryId = "food")
        val vm = viewModel(Profile.DEFAULT_PROFILE_ID)
        advanceUntilIdle()
        vm.applyPrefill(QuickEntryPrefill(amount = "12", note = "Cafe", review = QuickEntryReview(
            "voice-2", Profile.DEFAULT_PROFILE_ID, "one", LocalDate(2024, 1, 1), "USD", false)))
        advanceUntilIdle()
        assertEquals(listOf("food"), vm.state.value.suggestedCategoryIds)
        assertNull(vm.state.value.selectedCategoryId)
    }

    @Test fun `a review belonging to another profile cannot be saved`() = runTest(dispatcher) {
        val vm = viewModel(Profile.DEFAULT_PROFILE_ID)
        advanceUntilIdle()
        vm.applyPrefill(QuickEntryPrefill(amount = "9", review = QuickEntryReview(
            "other-draft", "other", "one", LocalDate(2024, 1, 1), "USD", true)))
        advanceUntilIdle()
        assertTrue(vm.state.value.accounts.isEmpty())
        vm.selectCategory("food")
        vm.save { error("wrong profile") }
        advanceUntilIdle()
        assertTrue(entries.isEmpty())
    }

    private fun verifySave(mode: QuickEntryMode, type: EntryType) = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setMode(mode)
        vm.pressKey("5")
        vm.setDateTime(LocalDate(2024, 1, 10), 21, 37)
        assertEquals(LocalDate(2024, 1, 10), vm.state.value.selectedDate)
        now = LocalDateTime(2024, 1, 11, 0, 1).toInstant(zone)
        var saved = false
        vm.save { saved = true }
        advanceUntilIdle()

        assertTrue(saved)
        val entry = entries.single()
        assertEquals(type, entry.entryType)
        assertEquals(LocalDateTime(2024, 1, 10, 21, 37), entry.occurredAt.toLocalDateTime(zone))
        assertEquals(if (mode == QuickEntryMode.TRANSFER) 2 else 1, entry.postings.size)
        assertEquals("one", entry.postings.first().accountId)
        if (mode == QuickEntryMode.TRANSFER) assertEquals("two", entry.postings.last().accountId)
        assertNull(vm.state.value.selectedDate)
        assertNull(vm.state.value.selectedHour)
        assertNull(vm.state.value.selectedMinute)
        assertEquals("0", vm.state.value.rawAmount)
    }

    @Test fun untouchedDateDefaultsToSaveInstant() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.pressKey("5")
        now = LocalDateTime(2024, 1, 11, 0, 1).toInstant(zone)
        vm.save { }
        advanceUntilIdle()
        assertEquals(now, entries.single().occurredAt)
    }
}
