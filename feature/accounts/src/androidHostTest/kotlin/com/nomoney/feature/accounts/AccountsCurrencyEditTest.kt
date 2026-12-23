package com.nomoney.feature.accounts

import com.nomoney.ledger.domain.*
import com.nomoney.ledger.repository.*
import com.nomoney.ledger.usecase.*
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
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsCurrencyEditTest {
    private val dispatcher = StandardTestDispatcher()
    private val usd = CurrencyCode("USD")
    private val account = Account("a", "Wallet", AccountType.CASH, usd, Money.zero(usd), LocalDate(2024, 1, 1))
    private val accounts = object : AccountRepository {
        var stored = account
        override suspend fun create(account: Account) = error("unexpected")
        override suspend fun archive(id: String) = error("unexpected")
        override fun getActive() = flowOf(listOf(stored))
        override fun getAll() = getActive()
        override suspend fun update(account: Account) = error("unexpected")
        override suspend fun getById(id: String) = stored.takeIf { it.id == id }
        override suspend fun updateSafely(expected: Account, proposed: Account): Boolean = false
    }
    private val ledger = object : LedgerEntryRepository {
        override suspend fun saveEntry(entry: LedgerEntry) = error("unexpected")
        override suspend fun update(entry: LedgerEntry) = error("unexpected")
        override suspend fun softDelete(id: String) = error("unexpected")
        override suspend fun getById(id: String): LedgerEntry? = null
        override fun getByAccount(accountId: String) = flowOf(emptyList<LedgerEntry>())
        override fun getAll() = flowOf(emptyList<LedgerEntry>())
        override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String) = false
    }
    private val profiles = object : ProfileRepository {
        override fun getActive() = flowOf(emptyList<Profile>())
        override fun getAll() = getActive()
        override suspend fun getById(id: String): Profile? = null
        override suspend fun create(profile: Profile) = error("unexpected")
        override suspend fun update(profile: Profile) = error("unexpected")
        override suspend fun archive(id: String) = error("unexpected")
        override suspend fun ensureDefaultProfile() = Unit
    }
    @BeforeTest fun setup() = Dispatchers.setMain(dispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    @Test fun rejectedCurrencyEditShowsErrorAndDoesNotSignalSuccess() = runTest(dispatcher) {
        val vm = AccountsViewModel(accounts, ledger, profiles, ActiveProfileConfig(null), BalanceService(),
            ReconciliationService(), CreateAccountUseCase(accounts), EditAccountUseCase(accounts),
            ArchiveAccountUseCase(accounts), CreateTransferUseCase(ledger))
        advanceUntilIdle()
        var saved = false
        vm.editAccount("a", "Changed", AccountType.CASH, "EUR", onSuccess = { saved = true })
        advanceUntilIdle()
        assertFalse(saved)
        assertEquals(account, accounts.stored)
        assertEquals("No se puede cambiar la moneda: verifica que el saldo inicial sea cero, no haya movimientos ni saldo mínimo configurado, y vuelve a intentarlo", vm.state.value.errorMessage)
        assertNull(vm.state.value.message)
    }
}
