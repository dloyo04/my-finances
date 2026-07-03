package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DashboardServiceTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val from = LocalDate(2026, 1, 1)
    private val to = LocalDate(2026, 1, 31)

    private fun account(id: String, name: String, opening: String, type: AccountType = AccountType.BANK) = Account(
        id = id,
        name = name,
        accountType = type,
        currency = usd,
        openingBalance = Money(BigDecimal.parseString(opening), usd),
        openingDate = LocalDate(2025, 1, 1),
    )

    private fun entry(
        id: String,
        type: EntryType,
        accountId: String,
        amount: String,
        occurredAt: LocalDate,
        categoryId: String? = null,
        currency: CurrencyCode = usd,
    ) = LedgerEntry(
        id = id,
        entryType = type,
        postings = listOf(Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString(amount), currency = currency)),
        occurredAt = occurredAt.let { Instant.parse("${it}T00:00:00Z") },
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryId = categoryId,
    )

    @Test
    fun `summarize computes income, expenses, and net savings for the period`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val account = account("acc-1", "Checking", "0")
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "1000", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.EXPENSE, "acc-1", "-300", LocalDate(2026, 1, 10)),
            entry("e3", EntryType.EXPENSE, "acc-1", "-200", LocalDate(2025, 12, 1)), // outside period
        )

        val summary = service.summarize(listOf(account), entries, from, to, usd)

        assertEquals(Money(BigDecimal.parseString("1000"), usd), summary.totalIncome)
        assertEquals(Money(BigDecimal.parseString("300"), usd), summary.totalExpenses)
        assertEquals(Money(BigDecimal.parseString("700"), usd), summary.netSavings)
    }

    @Test
    fun `summarize computes per-account and total balance`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val checking = account("acc-1", "Checking", "500")
        val savings = account("acc-2", "Savings", "1000")
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "200", LocalDate(2026, 1, 5)),
        )

        val summary = service.summarize(listOf(checking, savings), entries, from, to, usd)

        assertEquals(2, summary.accountBalances.size)
        assertEquals(Money(BigDecimal.parseString("700"), usd), summary.accountBalances.first { it.accountId == "acc-1" }.balance)
        assertEquals(Money(BigDecimal.parseString("1000"), usd), summary.accountBalances.first { it.accountId == "acc-2" }.balance)
        assertEquals(Money(BigDecimal.parseString("1700"), usd), summary.totalBalance)
    }

    @Test
    fun `summarize excludes non-liquid accounts from cash flow`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val liquid = account("acc-1", "Checking", "0")
        val reserved = account("acc-2", "Reserved", "0", type = AccountType.CREDIT_CARD_RESERVED)
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "100", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.INCOME, "acc-2", "9999", LocalDate(2026, 1, 5)),
        )

        val summary = service.summarize(listOf(liquid, reserved), entries, from, to, usd)

        assertEquals(Money(BigDecimal.parseString("100"), usd), summary.cashFlow)
    }

    @Test
    fun `summarize excludes archived entries`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val account = account("acc-1", "Checking", "0")
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "100", LocalDate(2026, 1, 5)).copy(archivedAt = Instant.parse("2026-01-06T00:00:00Z")),
        )

        val summary = service.summarize(listOf(account), entries, from, to, usd)

        assertEquals(Money.zero(usd), summary.totalIncome)
        assertEquals(Money.zero(usd), summary.totalBalance)
    }

    @Test
    fun `getDashboardSummary delegates to repositories`() = runTest {
        val accountRepository = FakeAccountRepository(listOf(account("acc-1", "Checking", "0")))
        val ledgerEntryRepository = FakeLedgerEntryRepository(
            listOf(entry("e1", EntryType.INCOME, "acc-1", "500", LocalDate(2026, 1, 5))),
        )
        val service = DashboardService(accountRepository, ledgerEntryRepository, FakeExchangeRateQuoteRepository())

        val summary = service.getDashboardSummary(from, to, usd, sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("500"), usd), summary.totalIncome)
    }

    @Test
    fun `summarize converts entries in another currency into the reporting currency`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val quotes = listOf(
            ExchangeRateQuote(
                id = "q1",
                sourceId = "paralelo",
                baseCurrency = usd,
                quoteCurrency = ves,
                rate = BigDecimal.parseString("50"),
                effectiveDate = LocalDate(2026, 1, 1),
            ),
        )
        val account = account("acc-1", "Checking", "0")
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "100", LocalDate(2026, 1, 5)), // USD, unchanged
            entry("e2", EntryType.INCOME, "acc-1", "5000", LocalDate(2026, 1, 6), currency = ves), // VES -> USD/50
        )

        val summary = service.summarize(listOf(account), entries, from, to, usd, quotes, sourceId = "paralelo")

        // 100 USD + (5000 VES / 50) = 100 + 100 = 200 USD, blended into a single total.
        assertEquals(Money(BigDecimal.parseString("200"), usd), summary.totalIncome)
        assertTrue(summary.skippedEntryIds.isEmpty())
    }

    @Test
    fun `summarize excludes entries with no available rate and records their id`() {
        val service = DashboardService(FakeAccountRepository(), FakeLedgerEntryRepository(), FakeExchangeRateQuoteRepository())
        val account = account("acc-1", "Checking", "0")
        val entries = listOf(
            entry("e1", EntryType.INCOME, "acc-1", "100", LocalDate(2026, 1, 5)),
            entry("e2", EntryType.INCOME, "acc-1", "5000", LocalDate(2026, 1, 6), currency = ves), // no quote supplied
        )

        val summary = service.summarize(listOf(account), entries, from, to, usd, quotes = emptyList(), sourceId = "paralelo")

        assertEquals(Money(BigDecimal.parseString("100"), usd), summary.totalIncome)
        assertEquals(listOf("e2"), summary.skippedEntryIds)
    }
}
