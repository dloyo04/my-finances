package com.myfinances.backup.data.mapper

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LedgerMappersTest {

    @Test
    fun `archived account round-trips with archivedAt intact`() {
        val original = Account(
            id = "acc-1",
            name = "Groceries Wallet",
            accountType = AccountType.CASH,
            currency = CurrencyCode("USD"),
            openingBalance = Money(BigDecimal.parseString("100.00"), CurrencyCode("USD")),
            openingDate = LocalDate(2024, 1, 1),
            archivedAt = Instant.parse("2026-04-01T00:00:00Z"),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.archivedAt, restored.archivedAt)
        assertNotNull(restored.archivedAt)
    }

    @Test
    fun `split entry round-trips with allocations and original id preserved`() {
        val posting = Posting(
            id = "p-1",
            ledgerEntryId = "e-1",
            accountId = "acc-1",
            amount = BigDecimal.parseString("-50.00"),
            currency = CurrencyCode("USD"),
        )
        val original = LedgerEntry(
            id = "e-1",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting),
            occurredAt = Instant.parse("2026-05-01T00:00:00Z"),
            recordedAt = Instant.parse("2026-05-01T00:00:00Z"),
            categoryAllocations = listOf(
                CategoryAllocation("cat-a", Money(BigDecimal.parseString("30.00"), CurrencyCode("USD"))),
                CategoryAllocation("cat-b", Money(BigDecimal.parseString("20.00"), CurrencyCode("USD"))),
            ),
        )

        val restored = original.toDto().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.categoryAllocations.size, restored.categoryAllocations.size)
        assertEquals(0, original.postings.single().amount.compareTo(restored.postings.single().amount))
    }

    @Test
    fun `ledger entry JSON round-trips through the DTO`() {
        val posting = Posting(
            id = "p-2",
            ledgerEntryId = "e-2",
            accountId = "acc-2",
            amount = BigDecimal.parseString("19.99"),
            currency = CurrencyCode("USD"),
        )
        val original = LedgerEntry(
            id = "e-2",
            entryType = EntryType.INCOME,
            postings = listOf(posting),
            occurredAt = Instant.parse("2026-05-02T00:00:00Z"),
            recordedAt = Instant.parse("2026-05-02T00:00:00Z"),
        )

        val json = Json.encodeToString(original.toDto())
        val decoded = Json.decodeFromString<com.myfinances.backup.data.dto.LedgerEntryDto>(json)
        val restored = decoded.toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(0, original.postings.single().amount.compareTo(restored.postings.single().amount))
    }
}
