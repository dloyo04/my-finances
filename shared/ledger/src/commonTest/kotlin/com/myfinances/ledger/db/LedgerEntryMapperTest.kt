package com.myfinances.ledger.db

import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Round-trip coverage for the [tags] JSON encode/decode boundary handled by
 * [LedgerEntry.toEntity] and [LedgerEntryEntity.toDomain].
 */
class LedgerEntryMapperTest {

    private val now = Instant.fromEpochSeconds(1_700_000_000L)

    private fun posting() = Posting(
        id = "p-1",
        ledgerEntryId = "e-1",
        accountId = "acc-1",
        amount = com.ionspin.kotlin.bignum.decimal.BigDecimal.fromInt(100),
        currency = com.myfinances.money.CurrencyCode("USD"),
    )

    private fun entry(tags: List<String> = emptyList()) = LedgerEntry(
        id = "e-1",
        entryType = EntryType.INCOME,
        postings = listOf(posting()),
        occurredAt = now,
        recordedAt = now,
        tags = tags,
    )

    @Test
    fun `toEntity encodes an empty tag list as the JSON array default`() {
        val entity = entry().toEntity()
        assertEquals("[]", entity.tags)
    }

    @Test
    fun `toEntity encodes tags as a JSON array`() {
        val entity = entry(listOf("vacation", "gift")).toEntity()
        assertEquals("[\"vacation\",\"gift\"]", entity.tags)
    }

    @Test
    fun `toDomain decodes the JSON array back into tags`() {
        val entity = entry(listOf("vacation", "gift")).toEntity()
        val domain = entity.toDomain(postings = listOf(posting()))
        assertEquals(listOf("vacation", "gift"), domain.tags)
    }

    @Test
    fun `round-trip preserves an empty tag list`() {
        val entity = entry().toEntity()
        val domain = entity.toDomain(postings = listOf(posting()))
        assertEquals(emptyList(), domain.tags)
    }
}
