package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class SubscriptionDetectorTest {
    private val usd = CurrencyCode("USD")
    private val profile = "personal"

    private fun account(id: String, profileId: String = profile, currency: CurrencyCode = usd) = Account(
        id = id,
        name = id,
        accountType = AccountType.CASH,
        currency = currency,
        openingBalance = Money(BigDecimal.ZERO, currency),
        openingDate = LocalDate(2025, 1, 1),
        profileId = profileId,
    )

    private fun expense(id: String, date: String, amount: String = "-12.99", payee: String = " Stream Service ", accountId: String = "a", currency: CurrencyCode = usd) =
        LedgerEntry(
            id = id,
            entryType = EntryType.EXPENSE,
            postings = listOf(Posting("$id-p", id, accountId, BigDecimal.parseString(amount), currency)),
            occurredAt = Instant.parse("${date}T12:00:00Z"),
            recordedAt = Instant.parse("${date}T12:00:00Z"),
            payee = payee,
        )

    @Test
    fun `three matching monthly expenses produce a user confirmation suggestion`() {
        val result = SubscriptionDetector.detect(
            profileId = profile,
            accounts = listOf(account("a")),
            entries = listOf(expense("jan", "2026-01-15"), expense("feb", "2026-02-15", payee = "stream   service"), expense("mar", "2026-03-15")),
        )

        assertEquals(1, result.size)
        assertEquals(profile, result.single().profileId)
        assertEquals("stream service", result.single().payee)
        assertEquals(Money(BigDecimal.parseString("12.99"), usd), result.single().amount)
        assertEquals(listOf("jan", "feb", "mar"), result.single().entryIds)
    }

    @Test
    fun `month end charges match when February clamps the day`() {
        val result = SubscriptionDetector.detect(
            profile,
            listOf(account("a")),
            listOf(expense("jan", "2026-01-31"), expense("feb", "2026-02-28"), expense("mar", "2026-03-31")),
        )

        assertEquals(1, result.size)
    }

    @Test
    fun `two monthly charges do not produce a suggestion`() {
        val result = SubscriptionDetector.detect(profile, listOf(account("a")), listOf(expense("jan", "2026-01-15"), expense("feb", "2026-02-15")))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `expenses from other or unknown accounts are excluded`() {
        val result = SubscriptionDetector.detect(
            profile,
            listOf(account("a"), account("other", "business")),
            listOf(
                expense("jan", "2026-01-15"),
                expense("feb", "2026-02-15", accountId = "other"),
                expense("mar", "2026-03-15", accountId = "missing"),
            ),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `different currencies never combine into one suggestion`() {
        val eur = CurrencyCode("EUR")
        val result = SubscriptionDetector.detect(
            profile,
            listOf(account("a"), account("eur", currency = eur)),
            listOf(expense("jan", "2026-01-15"), expense("feb", "2026-02-15", accountId = "eur", currency = eur), expense("mar", "2026-03-15")),
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `already suggested matching entries are not duplicated`() {
        val entries = listOf(expense("jan", "2026-01-15"), expense("feb", "2026-02-15"), expense("mar", "2026-03-15"))
        val first = SubscriptionDetector.detect(profile, listOf(account("a")), entries)
        val second = SubscriptionDetector.detect(profile, listOf(account("a")), entries)

        assertEquals(first, second)
        assertEquals(1, second.size)
    }
}
