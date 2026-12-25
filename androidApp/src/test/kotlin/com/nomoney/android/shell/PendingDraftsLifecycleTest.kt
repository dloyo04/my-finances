package com.nomoney.android.shell

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.nomoney.android.MainActivity
import com.nomoney.android.notifications.BankDraftDismissReceiver
import com.nomoney.android.notifications.BankDraftNotifier
import com.nomoney.android.notifications.BankNotificationDraftStore
import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.android.notifications.quickEntryRouteFromIntent
import com.nomoney.android.notifications.savedDraftCallback
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryTreeService
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.feature.quickentry.QuickEntryViewModel
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.ActiveProfileConfig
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
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = com.nomoney.android.notifications.DraftTestApplication::class)
class PendingDraftsLifecycleTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var app: Application
    private lateinit var store: BankNotificationDraftStore
    private val bank = PendingBankDraft("bank", "Banco demo", "EXPENSE", "12", "USD", "Compra", 1)
    private val voice = PendingBankDraft("voice", "Voz", "INCOME", "8", "USD", "Pago", 2)
    private val entries = mutableListOf<LedgerEntry>()
    private var failSave = false
    private val cancelled = mutableListOf<String>()
    private var completionCount = 0

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        app = ApplicationProvider.getApplicationContext()
        store = BankNotificationDraftStore(app)
        store.clearAll()
        assertTrue(store.addDraft(bank))
        assertTrue(store.addDraft(voice))
    }
    @After fun teardown() { store.clearAll(); Dispatchers.resetMain() }

    private fun savedCallback(route: QuickEntryNavRoute) = savedDraftCallback(route, store, { cancelled += it }) { completionCount++ }
    private fun notificationRoute(): QuickEntryNavRoute = quickEntryRouteFromIntent(BankDraftNotifier.launchIntent(app, bank))
    private fun ids() = BankNotificationDraftStore(app).drafts.value.map { it.id }

    @Test fun notificationLaunchAndCancelKeepBothDrafts() {
        val route = notificationRoute()
        assertEquals(QuickEntryNavRoute(mode = "EXPENSE", amount = "12", currency = "USD", accountName = "Banco demo", note = "Compra", draftId = "bank"), route)
        // Closing Quick Entry does not invoke the save callback.
        val onClose = { completionCount++ }
        onClose()
        assertEquals(listOf("voice", "bank"), ids())
        assertTrue(cancelled.isEmpty())
    }

    @Test fun notificationSaveFailureRetainsBothDrafts() = runTest(dispatcher) {
        val route = notificationRoute()
        val vm = viewModel()
        advanceUntilIdle()
        vm.pressKey("1")
        failSave = true
        vm.save(savedCallback(route))
        advanceUntilIdle()
        assertNotNull(vm.state.value.errorMessage)
        assertTrue(entries.isEmpty())
        assertEquals(listOf("voice", "bank"), ids())
        assertEquals(0, completionCount)
        assertTrue(cancelled.isEmpty())
    }

    @Test fun notificationSuccessfulSaveRemovesOnlyItsDraft() = runTest(dispatcher) {
        val route = notificationRoute()
        val vm = viewModel()
        advanceUntilIdle()
        vm.pressKey("1")
        vm.save(savedCallback(route))
        advanceUntilIdle()
        assertEquals(1, entries.size)
        assertEquals(listOf("voice"), ids())
        assertEquals(listOf("bank"), cancelled)
        assertEquals(1, completionCount)
    }

    @Test fun notificationDiscardRemovesOnlySelectedDraft() {
        val intent = Intent().putExtra(MainActivity.EXTRA_BANK_DRAFT_ID, bank.id)
        BankDraftDismissReceiver().onReceive(app, intent)
        assertEquals(listOf("voice"), ids())
        assertFalse(ids().contains(bank.id))
    }

    private fun viewModel(): QuickEntryViewModel {
        val currency = CurrencyCode("USD")
        val account = Account("account", "Banco demo", AccountType.CASH, currency, Money.zero(currency), LocalDate(2020, 1, 1))
        val accounts = object : AccountRepository {
            override suspend fun create(account: Account) = error("unexpected")
            override suspend fun archive(id: String) = error("unexpected")
            override fun getActive() = flowOf(listOf(account))
            override fun getAll() = getActive()
            override suspend fun update(account: Account) = error("unexpected")
            override suspend fun getById(id: String) = if (id == account.id) account else null
        }
        val ledger = object : LedgerEntryRepository {
            override suspend fun saveEntry(entry: LedgerEntry) { if (failSave) error("synthetic failure"); entries += entry }
            override suspend fun update(entry: LedgerEntry) = error("unexpected")
            override suspend fun softDelete(id: String) = error("unexpected")
            override suspend fun getById(id: String) = entries.firstOrNull { it.id == id }
            override fun getByAccount(accountId: String) = flowOf(entries.toList())
            override fun getAll() = flowOf(emptyList<LedgerEntry>())
            override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String) = false
        }
        val categories = object : CategoryRepository {
            override suspend fun create(category: Category) = error("unexpected")
            override suspend fun createAll(categories: List<Category>) = error("unexpected")
            override suspend fun update(category: Category) = error("unexpected")
            override suspend fun archive(id: String) = error("unexpected")
            override suspend fun getById(id: String): Category? = null
            override fun getActive() = flowOf(emptyList<Category>())
            override fun getAll() = getActive()
        }
        val quotes = object : ExchangeRateQuoteRepository {
            override suspend fun upsert(quote: ExchangeRateQuote) = error("unexpected")
            override fun getQuotesForSource(sourceId: String) = flowOf(emptyList<ExchangeRateQuote>())
            override fun getAllQuotes() = flowOf(emptyList<ExchangeRateQuote>())
        }
        return QuickEntryViewModel(accounts, ledger, categories, quotes, ActiveProfileConfig(null), CreateTransactionUseCase(ledger), CreateTransferUseCase(ledger), CreateCategoryUseCase(categories, CategoryTreeService()))
    }
}
