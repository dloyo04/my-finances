package com.nomoney.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class ConvertAccountCurrencyUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2026, 7, 1)
    private val now = Instant.parse("2026-07-01T12:00:00Z")

    private fun setup(initialAccount: Account, initialEntries: List<LedgerEntry> = emptyList()): Triple<ConvertAccountCurrencyUseCase, InMemoryAccounts, InMemoryEntries> {
        val accounts = InMemoryAccounts(listOf(initialAccount))
        val entries = InMemoryEntries(initialEntries)
        val useCase = ConvertAccountCurrencyUseCase(
            accountRepository = accounts,
            ledgerEntryRepository = entries,
            balanceService = BalanceService(),
            createAccountUseCase = CreateAccountUseCase(accounts),
            createTransferUseCase = CreateTransferUseCase(entries),
        )
        return Triple(useCase, accounts, entries)
    }

    @Test
    fun `rejects conversion when account balance is zero or negative`() = runTest {
        val zeroAccount = Account("a1", "Banesco", AccountType.BANK, usd, Money.zero(usd), date)
        val (useCase, accounts, entries) = setup(zeroAccount)

        val result = useCase(
            sourceAccountId = "a1",
            newAccountId = "a2",
            newAccountName = "Banesco VES",
            targetCurrency = ves,
            confirmedRate = BigDecimal.parseString("40"),
            destinationAmount = Money(BigDecimal.parseString("400"), ves),
            transferId = "t1",
            sourcePostingId = "p1",
            destinationPostingId = "p2",
            openingDate = date,
            occurredAt = now,
        )

        assertIs<ConvertAccountCurrencyUseCase.Result.NonPositiveBalance>(result)
        assertEquals(1, accounts.items.value.size)
        assertEquals(0, entries.items.value.size)
    }

    @Test
    fun `converts full positive balance into new account and leaves original account at zero`() = runTest {
        val source = Account("a1", "Mercantil", AccountType.BANK, usd, Money(BigDecimal.parseString("100"), usd), date)
        val (useCase, accounts, entries) = setup(source)

        val result = useCase(
            sourceAccountId = "a1",
            newAccountId = "a2",
            newAccountName = "Mercantil (VES)",
            targetCurrency = ves,
            confirmedRate = BigDecimal.parseString("50"),
            destinationAmount = Money(BigDecimal.parseString("5000"), ves),
            transferId = "t1",
            sourcePostingId = "p1",
            destinationPostingId = "p2",
            openingDate = date,
            occurredAt = now,
        )

        val converted = assertIs<ConvertAccountCurrencyUseCase.Result.Converted>(result)
        assertEquals("a2", converted.newAccount.id)
        assertEquals(ves, converted.newAccount.currency)
        assertEquals(0, converted.transferredSourceAmount.amount.compareTo(BigDecimal.parseString("100")))
        assertEquals(0, converted.receivedDestinationAmount.amount.compareTo(BigDecimal.parseString("5000")))

        val balanceService = BalanceService()
        val postings = entries.items.value.flatMap { e -> e.postings.map { PostingWithArchiveFlag(it, e.archivedAt != null) } }
        val sourceBalance = balanceService.calculateBalance(source, postings)
        val newBalance = balanceService.calculateBalance(converted.newAccount, postings)
        assertEquals(0, sourceBalance.amount.compareTo(BigDecimal.ZERO))
        assertEquals(0, newBalance.amount.compareTo(BigDecimal.parseString("5000")))
        assertEquals(EntryType.TRANSFER, entries.items.value.single().entryType)
    }

    @Test
    fun `rejects same currency conversion`() = runTest {
        val source = Account("a1", "Caja", AccountType.CASH, usd, Money(BigDecimal.parseString("25"), usd), date)
        val (useCase, _, _) = setup(source)

        val result = useCase(
            sourceAccountId = "a1",
            newAccountId = "a2",
            newAccountName = "Caja 2",
            targetCurrency = usd,
            confirmedRate = BigDecimal.ONE,
            destinationAmount = Money(BigDecimal.parseString("25"), usd),
            transferId = "t1",
            sourcePostingId = "p1",
            destinationPostingId = "p2",
            openingDate = date,
            occurredAt = now,
        )

        assertIs<ConvertAccountCurrencyUseCase.Result.SameCurrency>(result)
    }

    private class InMemoryAccounts(initial: List<Account>) : AccountRepository {
        val items = MutableStateFlow(initial)
        override suspend fun create(account: Account) { items.value = items.value + account }
        override suspend fun archive(id: String) {}
        override suspend fun archiveIfNotLastActive(id: String): Boolean = false
        override fun getActive(): Flow<List<Account>> = items.map { list -> list.filter { it.archivedAt == null } }
        override fun getAll(): Flow<List<Account>> = items
        override suspend fun update(account: Account) { items.value = items.value.map { if (it.id == account.id) account else it } }
        override suspend fun updateSafely(expected: Account, proposed: Account): Boolean {
            if (items.value.none { it == expected }) return false
            update(proposed)
            return true
        }
        override suspend fun getById(id: String): Account? = items.value.firstOrNull { it.id == id }
    }

    private class InMemoryEntries(initial: List<LedgerEntry>) : LedgerEntryRepository {
        val items = MutableStateFlow(initial)
        override suspend fun saveEntry(entry: LedgerEntry) { items.value = items.value + entry }
        override suspend fun update(entry: LedgerEntry) { items.value = items.value.map { if (it.id == entry.id) entry else it } }
        override suspend fun softDelete(id: String) {}
        override suspend fun getById(id: String): LedgerEntry? = items.value.firstOrNull { it.id == id }
        override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> = items.map { list -> list.filter { e -> e.postings.any { it.accountId == accountId } } }
        override fun getAll(): Flow<List<LedgerEntry>> = items
        override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean = false
    }
}
