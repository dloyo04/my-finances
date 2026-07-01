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
import kotlin.test.assertNull

class DeleteTransactionUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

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
    fun `deleting without confirmation requires confirmation first`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(expenseEntry()))
        val useCase = DeleteTransactionUseCase(repository)

        val result = useCase("entry-1", confirmed = false)

        assertEquals(DeleteTransactionUseCase.Result.RequiresConfirmation, result)
        assertNull(repository.getById("entry-1")?.archivedAt)
    }

    @Test
    fun `deleting with confirmation soft-deletes the entry`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(expenseEntry()))
        val useCase = DeleteTransactionUseCase(repository)

        val result = useCase("entry-1", confirmed = true)

        assertEquals(DeleteTransactionUseCase.Result.Deleted, result)
        assertEquals(1, repository.getById("entry-1")?.postings?.size)
    }
}
