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
import kotlin.test.assertFailsWith

class CreateTransactionUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun expenseEntry(id: String = "entry-1") = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(
                id = "post-1",
                ledgerEntryId = id,
                accountId = "acc-1",
                amount = BigDecimal.parseString("-20.00"),
                currency = usd,
            ),
        ),
        occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        categoryId = "cat-groceries",
    )

    @Test
    fun `creating an income or expense transaction persists it`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransactionUseCase(repository)

        useCase(expenseEntry())

        assertEquals(expenseEntry(), repository.getById("entry-1"))
    }

    @Test
    fun `creating a transaction with entry type transfer is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransactionUseCase(repository)
        val transferEntry = LedgerEntry(
            id = "entry-2",
            entryType = EntryType.TRANSFER,
            postings = listOf(
                Posting(id = "p1", ledgerEntryId = "entry-2", accountId = "acc-1", amount = BigDecimal.parseString("-10.00"), currency = usd),
                Posting(id = "p2", ledgerEntryId = "entry-2", accountId = "acc-2", amount = BigDecimal.parseString("10.00"), currency = usd),
            ),
            occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
            recordedAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        )

        assertFailsWith<IllegalArgumentException> {
            useCase(transferEntry)
        }
    }
}
