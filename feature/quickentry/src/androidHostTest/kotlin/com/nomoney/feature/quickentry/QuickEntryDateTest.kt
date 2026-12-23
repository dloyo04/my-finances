package com.nomoney.feature.quickentry

import com.nomoney.categorization.domain.Category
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
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.CreateTransferUseCase
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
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
        override fun getAll() = flowOf(emptyList<LedgerEntry>())
        override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String) = false
    }
    private val categories = object : CategoryRepository {
        override suspend fun create(category: Category) = error("unexpected")
        override suspend fun createAll(categories: List<Category>) = error("unexpected")
        override suspend fun update(category: Category) = error("unexpected")
        override suspend fun archive(id: String) = error("unexpected")
        override suspend fun getById(id: String): Category? = null
        override fun getActive() = flowOf(emptyList<Category>())
        override fun getAll() = getActive()
    }
    private val quotes = object : ExchangeRateQuoteRepository {
        override suspend fun upsert(quote: ExchangeRateQuote) = error("unexpected")
        override fun getQuotesForSource(sourceId: String) = flowOf(emptyList<ExchangeRateQuote>())
        override fun getAllQuotes() = flowOf(emptyList<ExchangeRateQuote>())
    }

    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    private fun viewModel() = QuickEntryViewModel(
        accountRepository, ledger, categories, quotes, ActiveProfileConfig(null),
        CreateTransactionUseCase(ledger), CreateTransferUseCase(ledger),
        CreateCategoryUseCase(categories, CategoryTreeService()), clock,
    )

    @Test fun expenseKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.EXPENSE, EntryType.EXPENSE)
    @Test fun incomeKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.INCOME, EntryType.INCOME)
    @Test fun transferKeepsSelectedDateAcrossMidnightAndResets() = verifySave(QuickEntryMode.TRANSFER, EntryType.TRANSFER)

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
