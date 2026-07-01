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

class EditTransactionUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

    private fun expenseEntry(id: String = "entry-1", note: String? = null) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "post-1", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-20.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
        note = note,
    )

    private fun adjustmentEntry(id: String = "entry-adj") = LedgerEntry(
        id = id,
        entryType = EntryType.ADJUSTMENT,
        postings = listOf(
            Posting(id = "post-adj", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("5.00"), currency = usd),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    @Test
    fun `editing a regular transaction updates it in the repository`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(expenseEntry()))
        val useCase = EditTransactionUseCase(repository)

        val edited = expenseEntry(note = "updated note")
        val result = useCase(edited)

        assertEquals(EditTransactionUseCase.Result.Updated, result)
        assertEquals("updated note", repository.getById("entry-1")?.note)
    }

    @Test
    fun `editing a reconciliation adjustment entry is blocked`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(adjustmentEntry()))
        val useCase = EditTransactionUseCase(repository)

        val result = useCase(adjustmentEntry())

        assertEquals(EditTransactionUseCase.Result.CannotEditReconciliationAdjustment, result)
    }

    @Test
    fun `editing an entry that does not exist reports not found`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = EditTransactionUseCase(repository)

        val result = useCase(expenseEntry(id = "missing"))

        assertEquals(EditTransactionUseCase.Result.NotFound, result)
    }
}
