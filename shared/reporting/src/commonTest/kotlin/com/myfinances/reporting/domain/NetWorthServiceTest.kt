package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NetWorthServiceTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val ves = CurrencyCode("VES")
    private val onDate = LocalDate(2026, 7, 8)
    private val sourceId = "default-bcv"

    private fun account(
        id: String,
        name: String,
        opening: String,
        currency: CurrencyCode = usd,
        type: AccountType = AccountType.BANK,
        archivedAt: Instant? = null,
    ) = Account(
        id = id,
        name = name,
        accountType = type,
        currency = currency,
        openingBalance = Money(BigDecimal.parseString(opening), currency),
        openingDate = LocalDate(2025, 1, 1),
        archivedAt = archivedAt,
    )

    private fun quote(base: CurrencyCode, quoteCurrency: CurrencyCode, rate: String) = ExchangeRateQuote(
        id = "${base.value}-${quoteCurrency.value}",
        sourceId = sourceId,
        baseCurrency = base,
        quoteCurrency = quoteCurrency,
        rate = BigDecimal.parseString(rate),
        effectiveDate = onDate,
    )

    @Test
    fun `same-currency accounts sum with sign preserved`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "2000")
        val credit = account("acc-2", "Credit", "0", type = AccountType.CREDIT_CARD_RESERVED)
        val entries = listOf(
            spendEntry("acc-2", "-500"),
        )

        val result = service.compute(listOf(checking, credit), entries, emptyList(), sourceId, onDate)

        assertEquals(Money(BigDecimal.parseString("1500"), usd), result.total)
    }

    @Test
    fun `foreign-currency account converts using the supplied quote`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "2000")
        val eurSavings = account("acc-2", "EUR Savings", "500", currency = eur)
        val quotes = listOf(quote(eur, usd, "1.08"))

        val result = service.compute(listOf(checking, eurSavings), emptyList(), quotes, sourceId, onDate)

        assertEquals(Money(BigDecimal.parseString("2540"), usd), result.total)
        assertEquals(
            Money(BigDecimal.parseString("540"), usd),
            result.contributions.single { it.accountId == "acc-2" }.amount,
        )
    }

    @Test
    fun `debt-marked entry is excluded from net worth by default (QW-S4)`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "1000")
        val debtEntry = spendEntry("acc-1", "-300").copy(
            debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null),
        )
        val normalEntry = spendEntry("acc-1", "-100")

        val result = service.compute(listOf(checking), listOf(debtEntry, normalEntry), emptyList(), sourceId, onDate)

        assertEquals(Money(BigDecimal.parseString("900"), usd), result.total)
    }

    @Test
    fun `debt-marked entry is included under ONLY_DEBT and ALL (QW-S5)`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "1000")
        val debtEntry = spendEntry("acc-1", "-300").copy(
            debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null),
        )
        val normalEntry = spendEntry("acc-1", "-100")
        val entries = listOf(debtEntry, normalEntry)

        val onlyDebt = service.compute(listOf(checking), entries, emptyList(), sourceId, onDate, debtFilter = DebtFilter.ONLY_DEBT)
        assertEquals(Money(BigDecimal.parseString("700"), usd), onlyDebt.total)

        val all = service.compute(listOf(checking), entries, emptyList(), sourceId, onDate, debtFilter = DebtFilter.ALL)
        assertEquals(Money(BigDecimal.parseString("600"), usd), all.total)
    }

    @Test
    fun `null debtInfo entry is always included except under ONLY_DEBT (QW-S6)`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "1000")
        val normalEntry = spendEntry("acc-1", "-100")

        val excludeDebt = service.compute(listOf(checking), listOf(normalEntry), emptyList(), sourceId, onDate, debtFilter = DebtFilter.EXCLUDE_DEBT)
        assertEquals(Money(BigDecimal.parseString("900"), usd), excludeDebt.total)

        val all = service.compute(listOf(checking), listOf(normalEntry), emptyList(), sourceId, onDate, debtFilter = DebtFilter.ALL)
        assertEquals(Money(BigDecimal.parseString("900"), usd), all.total)

        val onlyDebt = service.compute(listOf(checking), listOf(normalEntry), emptyList(), sourceId, onDate, debtFilter = DebtFilter.ONLY_DEBT)
        assertEquals(Money(BigDecimal.parseString("1000"), usd), onlyDebt.total)
    }

    @Test
    fun `archived account does not contribute to net worth`() {
        val service = NetWorthService()
        val oldWallet = account("acc-1", "Old Wallet", "1000", archivedAt = Clock.System.now())

        val result = service.compute(listOf(oldWallet), emptyList(), emptyList(), sourceId, onDate)

        assertEquals(Money.zero(usd), result.total)
        assertTrue(result.contributions.isEmpty())
    }

    @Test
    fun `unpriced account is excluded from the total and surfaced explicitly`() {
        val service = NetWorthService()
        val checking = account("acc-1", "Checking", "2000")
        val vesAccount = account("acc-2", "VES wallet", "5000", currency = ves)

        val result = service.compute(listOf(checking, vesAccount), emptyList(), emptyList(), sourceId, onDate)

        assertEquals(Money(BigDecimal.parseString("2000"), usd), result.total)
        assertEquals(1, result.unpriced.size)
        assertEquals("acc-2", result.unpriced.single().accountId)
        assertTrue(result.contributions.none { it.accountId == "acc-2" })
    }

    private fun spendEntry(accountId: String, amount: String) = LedgerEntry(
        id = "e-$accountId-$amount",
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(
                id = "p-$accountId-$amount",
                ledgerEntryId = "e-$accountId-$amount",
                accountId = accountId,
                amount = BigDecimal.parseString(amount),
                currency = usd,
            ),
        ),
        occurredAt = Instant.parse("2026-07-01T00:00:00Z"),
        recordedAt = Instant.parse("2026-07-01T00:00:00Z"),
    )
}
