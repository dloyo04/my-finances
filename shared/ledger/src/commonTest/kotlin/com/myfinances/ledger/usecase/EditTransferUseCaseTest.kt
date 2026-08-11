package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class EditTransferUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)
    private val editedAt = Instant.fromEpochMilliseconds(1_700_050_000_000L)
    private val archivedAtInstant = Instant.fromEpochMilliseconds(1_700_100_000_000L)

    private fun sameCurrencyTransfer(
        id: String = "entry-transfer",
        sourcePostingId: String = "post-src",
        destinationPostingId: String = "post-dst",
        sourceAmount: BigDecimal = BigDecimal.parseString("-50.00"),
        destinationAmount: BigDecimal = BigDecimal.parseString("50.00"),
        reversedOrder: Boolean = false,
    ): LedgerEntry {
        val source = Posting(id = sourcePostingId, ledgerEntryId = id, accountId = "acc-1", amount = sourceAmount, currency = usd)
        val destination = Posting(id = destinationPostingId, ledgerEntryId = id, accountId = "acc-2", amount = destinationAmount, currency = usd)
        return LedgerEntry(
            id = id,
            entryType = EntryType.TRANSFER,
            postings = if (reversedOrder) listOf(destination, source) else listOf(source, destination),
            occurredAt = occurredAt,
            recordedAt = occurredAt,
        )
    }

    private fun crossCurrencyTransfer(
        id: String = "entry-transfer-fx",
        sourceAmount: BigDecimal = BigDecimal.parseString("-100.00"),
        destinationAmount: BigDecimal = BigDecimal.parseString("85.00"),
    ) = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(id = "post-src", ledgerEntryId = id, accountId = "acc-usd", amount = sourceAmount, currency = usd),
            Posting(id = "post-dst", ledgerEntryId = id, accountId = "acc-eur", amount = destinationAmount, currency = eur),
        ),
        occurredAt = occurredAt,
        recordedAt = occurredAt,
    )

    @Test
    fun `note-only edit keeps the stored cross-currency destination amount byte-identical`() = runTest {
        val entry = crossCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("100.00"), usd),
                occurredAt = editedAt,
                note = "updated note only",
            ),
        )

        assertEquals(EditTransferResult.Updated, result)
        val stored = repository.getById(entry.id)
        val destination = stored?.postings?.single { it.id == "post-dst" }
        assertNotNull(destination)
        assertEquals(0, destination.amount.compareTo(BigDecimal.parseString("85.00")))
        assertEquals(eur, destination.currency)
        assertEquals("updated note only", stored.note)
    }

    @Test
    fun `amount change in a same-currency transfer mirrors the destination leg`() = runTest {
        val entry = sameCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("75.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.Updated, result)
        val stored = repository.getById(entry.id)
        val source = stored?.postings?.single { it.id == "post-src" }
        val destination = stored?.postings?.single { it.id == "post-dst" }
        assertNotNull(source)
        assertNotNull(destination)
        assertEquals(0, source.amount.compareTo(BigDecimal.parseString("-75.00")))
        assertEquals(0, destination.amount.compareTo(BigDecimal.parseString("75.00")))
    }

    @Test
    fun `amount change in a cross-currency transfer without rate or destination reports missing conversion info`() = runTest {
        val entry = crossCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("150.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.MissingConversionInfo, result)
    }

    @Test
    fun `amount change in a cross-currency transfer with a rate computes the destination amount`() = runTest {
        val entry = crossCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("150.00"), usd),
                rate = BigDecimal.parseString("0.85"),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.Updated, result)
        val stored = repository.getById(entry.id)
        val destination = stored?.postings?.single { it.id == "post-dst" }
        assertNotNull(destination)
        assertEquals(0, destination.amount.compareTo(BigDecimal.parseString("127.50")))
    }

    @Test
    fun `postings supplied in reversed order still resolve the same source and destination legs`() = runTest {
        val entry = sameCurrencyTransfer(reversedOrder = true)
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("75.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.Updated, result)
        val stored = repository.getById(entry.id)
        val source = stored?.postings?.single { it.id == "post-src" }
        val destination = stored?.postings?.single { it.id == "post-dst" }
        assertNotNull(source)
        assertNotNull(destination)
        assertEquals(0, source.amount.compareTo(BigDecimal.parseString("-75.00")))
        assertEquals(0, destination.amount.compareTo(BigDecimal.parseString("75.00")))
    }

    @Test
    fun `editing a non-transfer entry reports not a transfer`() = runTest {
        val expense = LedgerEntry(
            id = "entry-expense",
            entryType = EntryType.EXPENSE,
            postings = listOf(Posting(id = "post-1", ledgerEntryId = "entry-expense", accountId = "acc-1", amount = BigDecimal.parseString("-20.00"), currency = usd)),
            occurredAt = occurredAt,
            recordedAt = occurredAt,
        )
        val repository = FakeLedgerEntryRepository(listOf(expense))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = expense.id,
                sourceAmount = Money(BigDecimal.parseString("20.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.NotATransfer, result)
    }

    @Test
    fun `zero or negative source amount reports invalid amount`() = runTest {
        val entry = sameCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val zeroResult = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.ZERO, usd),
                occurredAt = editedAt,
            ),
        )
        val negativeResult = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("-10.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.InvalidAmount, zeroResult)
        assertEquals(EditTransferResult.InvalidAmount, negativeResult)
    }

    @Test
    fun `a zero source amount that would leave a leg at zero is rejected before touching postings`() = runTest {
        val entry = sameCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.ZERO, usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.InvalidAmount, result)
        // Rejected as InvalidAmount before construction, so Posting.init's own non-zero
        // invariant never has to catch a zero-amount leg here.
        val stored = repository.getById(entry.id)
        assertNotNull(stored)
        assertEquals(0, stored.postings.single { it.id == "post-src" }.amount.compareTo(BigDecimal.parseString("-50.00")))
    }

    @Test
    fun `editing an archived transfer is rejected`() = runTest {
        val entry = sameCurrencyTransfer().copy(archivedAt = archivedAtInstant)
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("75.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.CannotEditArchivedEntry, result)
    }

    @Test
    fun `editing an entry that does not exist reports not found`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = "missing",
                sourceAmount = Money(BigDecimal.parseString("75.00"), usd),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.NotFound, result)
    }

    @Test
    fun `accounts on both legs are unchanged after a successful edit`() = runTest {
        val entry = crossCurrencyTransfer()
        val repository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = EditTransferUseCase(repository)

        val result = useCase(
            EditTransferRequest(
                entryId = entry.id,
                sourceAmount = Money(BigDecimal.parseString("150.00"), usd),
                rate = BigDecimal.parseString("0.85"),
                occurredAt = editedAt,
            ),
        )

        assertEquals(EditTransferResult.Updated, result)
        val stored = repository.getById(entry.id)
        val source = stored?.postings?.single { it.id == "post-src" }
        val destination = stored?.postings?.single { it.id == "post-dst" }
        assertEquals("acc-usd", source?.accountId)
        assertEquals("acc-eur", destination?.accountId)
    }
}
