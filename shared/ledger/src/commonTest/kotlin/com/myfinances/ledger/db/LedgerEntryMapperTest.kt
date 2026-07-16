package com.myfinances.ledger.db

import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * Round-trip coverage for the [tags] JSON encode/decode boundary and the [debtInfo]
 * flattened-column boundary, both handled by [LedgerEntry.toEntity] and
 * [LedgerEntryEntity.toDomain].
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

    private fun entry(tags: List<String> = emptyList(), debtInfo: DebtInfo? = null) = LedgerEntry(
        id = "e-1",
        entryType = EntryType.INCOME,
        postings = listOf(posting()),
        occurredAt = now,
        recordedAt = now,
        tags = tags,
        debtInfo = debtInfo,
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

    // -------------------------------------------------------------------------
    // debtInfo flattened-column boundary
    // -------------------------------------------------------------------------

    @Test
    fun `toEntity flattens a null debtInfo to four null columns`() {
        val entity = entry().toEntity()
        assertNull(entity.debtDirection)
        assertNull(entity.debtCounterpartyName)
        assertNull(entity.debtStatus)
        assertNull(entity.debtSettledAt)
    }

    @Test
    fun `round-trip preserves a null debtInfo`() {
        val entity = entry().toEntity()
        val domain = entity.toDomain(postings = listOf(posting()))
        assertNull(domain.debtInfo)
    }

    @Test
    fun `round-trip preserves an OPEN debtInfo`() {
        val debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null)
        val entity = entry(debtInfo = debtInfo).toEntity()

        assertEquals("OWE", entity.debtDirection)
        assertEquals("Alice", entity.debtCounterpartyName)
        assertEquals("OPEN", entity.debtStatus)
        assertNull(entity.debtSettledAt)

        val domain = entity.toDomain(postings = listOf(posting()))
        assertEquals(debtInfo, domain.debtInfo)
    }

    @Test
    fun `round-trip preserves a SETTLED debtInfo`() {
        val debtInfo = DebtInfo(DebtDirection.OWED_TO_ME, "Bob", DebtStatus.SETTLED, now)
        val entity = entry(debtInfo = debtInfo).toEntity()

        assertEquals(now.toEpochMilliseconds(), entity.debtSettledAt)

        val domain = entity.toDomain(postings = listOf(posting()))
        assertEquals(debtInfo, domain.debtInfo)
    }

    @Test
    fun `toDomain fails loudly when debt columns are partially null`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = "OWE",
            debtCounterpartyName = null,
            debtStatus = "OPEN",
            debtSettledAt = null,
        )

        assertFailsWith<IllegalStateException> {
            corrupt.toDomain(postings = listOf(posting()))
        }
    }

    @Test
    fun `toDomain fails loudly when only settledAt is set among null core columns`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = null,
            debtCounterpartyName = null,
            debtStatus = null,
            debtSettledAt = now.toEpochMilliseconds(),
        )

        assertFailsWith<IllegalStateException> {
            corrupt.toDomain(postings = listOf(posting()))
        }
    }

    @Test
    fun `toDomain fails loudly when core columns are set but status-settledAt invariant is violated`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = "OWE",
            debtCounterpartyName = "Alice",
            debtStatus = "SETTLED",
            debtSettledAt = null,
        )

        assertFailsWith<IllegalArgumentException> {
            corrupt.toDomain(postings = listOf(posting()))
        }
    }

    // -------------------------------------------------------------------------
    // toDomainOrRecover — lenient path used by the repository read side, isolates
    // a single corrupted row's debt columns instead of throwing through the whole list
    // -------------------------------------------------------------------------

    @Test
    fun `toDomainOrRecover recovers a corrupt row with debtInfo null instead of throwing`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = "OWE",
            debtCounterpartyName = null,
            debtStatus = "OPEN",
            debtSettledAt = null,
        )

        val recovered = corrupt.toDomainOrRecover(postings = listOf(posting()), onCorruptDebtInfo = {})

        assertNull(recovered.debtInfo)
        assertEquals("e-1", recovered.id)
    }

    @Test
    fun `toDomainOrRecover invokes the corruption callback with a descriptive message`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = "OWE",
            debtCounterpartyName = null,
            debtStatus = "OPEN",
            debtSettledAt = null,
        )

        var loggedMessage: String? = null
        corrupt.toDomainOrRecover(
            postings = listOf(posting()),
            onCorruptDebtInfo = { loggedMessage = it },
        )

        assertEquals(true, loggedMessage?.contains("e-1"))
    }

    @Test
    fun `toDomainOrRecover recovers when only settledAt is set among null core columns`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = null,
            debtCounterpartyName = null,
            debtStatus = null,
            debtSettledAt = now.toEpochMilliseconds(),
        )

        val recovered = corrupt.toDomainOrRecover(postings = listOf(posting()), onCorruptDebtInfo = {})

        assertNull(recovered.debtInfo)
    }

    @Test
    fun `toDomainOrRecover recovers when the status-settledAt invariant is violated`() {
        val corrupt = entry().toEntity().copy(
            debtDirection = "OWE",
            debtCounterpartyName = "Alice",
            debtStatus = "SETTLED",
            debtSettledAt = null,
        )

        val recovered = corrupt.toDomainOrRecover(postings = listOf(posting()), onCorruptDebtInfo = {})

        assertNull(recovered.debtInfo)
    }

    @Test
    fun `toDomainOrRecover does not invoke the callback for a clean row`() {
        val debtInfo = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null)
        val entity = entry(debtInfo = debtInfo).toEntity()

        var called = false
        val recovered = entity.toDomainOrRecover(
            postings = listOf(posting()),
            onCorruptDebtInfo = { called = true },
        )

        assertEquals(false, called)
        assertEquals(debtInfo, recovered.debtInfo)
    }
}
