package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DeleteTransferUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

    private fun transferEntry(id: String = "transfer-1") = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(id = "post-src", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-50.00"), currency = usd),
            Posting(id = "post-dst", ledgerEntryId = id, accountId = "acc-2", amount = BigDecimal.parseString("50.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    private fun expenseEntry(id: String = "entry-1") = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "post-1", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-20.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    @Test
    fun `deleting a transfer reverses both legs by archiving the entry`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(transferEntry()))
        val useCase = DeleteTransferUseCase(repository)

        val result = useCase("transfer-1")

        assertEquals(DeleteTransferUseCase.Result.Deleted, result)
        val stored = repository.getById("transfer-1")
        assertNotNull(stored?.archivedAt)
        assertEquals(2, stored?.postings?.size)
    }

    @Test
    fun `deleting an entry that is not a transfer is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(expenseEntry()))
        val useCase = DeleteTransferUseCase(repository)

        val result = useCase("entry-1")

        assertEquals(DeleteTransferUseCase.Result.NotATransfer, result)
    }

    @Test
    fun `deleting a transfer that does not exist reports not found`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = DeleteTransferUseCase(repository)

        val result = useCase("missing")

        assertEquals(DeleteTransferUseCase.Result.NotFound, result)
    }
}
