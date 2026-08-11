package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class EditTransactionUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)
    private val archivedAtInstant = Instant.fromEpochMilliseconds(1_700_100_000_000L)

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

    private fun transferEntry(
        id: String = "entry-transfer",
        sourceAmount: BigDecimal = BigDecimal.parseString("-50.00"),
        destinationAmount: BigDecimal = BigDecimal.parseString("50.00"),
    ) = LedgerEntry(
        id = id,
        entryType = EntryType.TRANSFER,
        postings = listOf(
            Posting(id = "post-src", ledgerEntryId = id, accountId = "acc-1", amount = sourceAmount, currency = usd),
            Posting(id = "post-dst", ledgerEntryId = id, accountId = "acc-2", amount = destinationAmount, currency = usd),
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

    @Test
    fun `editing a transfer updates both postings`() = runTest {
        val repository = FakeLedgerEntryRepository(listOf(transferEntry()))
        val useCase = EditTransactionUseCase(repository)

        val edited = transferEntry(
            sourceAmount = BigDecimal.parseString("-75.00"),
            destinationAmount = BigDecimal.parseString("75.00"),
        )
        val result = useCase(edited)

        assertEquals(EditTransactionUseCase.Result.Updated, result)
        val stored = repository.getById("entry-transfer")
        val sourcePosting = stored?.postings?.single { it.id == "post-src" }
        val destinationPosting = stored?.postings?.single { it.id == "post-dst" }
        assertNotNull(sourcePosting)
        assertNotNull(destinationPosting)
        assertEquals(0, sourcePosting.amount.compareTo(BigDecimal.parseString("-75.00")))
        assertEquals(0, destinationPosting.amount.compareTo(BigDecimal.parseString("75.00")))
    }

    @Test
    fun `editing a reconciled entry persists it as unreconciled`() = runTest {
        val reconciled = expenseEntry().copy(reconciliationStatus = ReconciliationStatus.RECONCILED)
        val repository = FakeLedgerEntryRepository(listOf(reconciled))
        val useCase = EditTransactionUseCase(repository)

        val result = useCase(reconciled.copy(note = "updated after reconciliation"))

        assertEquals(EditTransactionUseCase.Result.Updated, result)
        assertEquals(ReconciliationStatus.UNRECONCILED, repository.getById("entry-1")?.reconciliationStatus)
    }

    @Test
    fun `editing a debt-marked entry leaves debtInfo unchanged`() = runTest {
        val debtInfo = DebtInfo(
            direction = DebtDirection.OWE,
            counterpartyName = "Alex",
            status = DebtStatus.OPEN,
            settledAt = null,
        )
        val debtEntry = expenseEntry().copy(debtInfo = debtInfo)
        val repository = FakeLedgerEntryRepository(listOf(debtEntry))
        val useCase = EditTransactionUseCase(repository)

        val result = useCase(debtEntry.copy(note = "grocery run"))

        assertEquals(EditTransactionUseCase.Result.Updated, result)
        assertEquals(debtInfo, repository.getById("entry-1")?.debtInfo)
    }

    @Test
    fun `an entryType change is rejected and the stored entry stays unchanged`() = runTest {
        val original = expenseEntry()
        val repository = FakeLedgerEntryRepository(listOf(original))
        val useCase = EditTransactionUseCase(repository)

        val asTransfer = LedgerEntry(
            id = original.id,
            entryType = EntryType.TRANSFER,
            postings = listOf(
                Posting(id = "post-src", ledgerEntryId = original.id, accountId = "acc-1", amount = BigDecimal.parseString("-20.00"), currency = usd),
                Posting(id = "post-dst", ledgerEntryId = original.id, accountId = "acc-2", amount = BigDecimal.parseString("20.00"), currency = usd),
            ),
            occurredAt = occurredAt,
            recordedAt = occurredAt,
        )
        val result = useCase(asTransfer)

        assertEquals(EditTransactionUseCase.Result.CannotChangeEntryType, result)
        assertEquals(original, repository.getById("entry-1"))
    }

    @Test
    fun `editing an archived entry is rejected`() = runTest {
        val archived = expenseEntry().copy(archivedAt = archivedAtInstant)
        val repository = FakeLedgerEntryRepository(listOf(archived))
        val useCase = EditTransactionUseCase(repository)

        val result = useCase(archived.copy(note = "should not persist"))

        assertEquals(EditTransactionUseCase.Result.CannotEditArchivedEntry, result)
    }

    @Test
    fun `an incoming entry with archivedAt null does not unarchive a stored archived entry`() = runTest {
        val archived = expenseEntry().copy(archivedAt = archivedAtInstant)
        val repository = FakeLedgerEntryRepository(listOf(archived))
        val useCase = EditTransactionUseCase(repository)

        val incomingWithClearedArchivedAt = archived.copy(archivedAt = null, note = "sneaky unarchive attempt")
        val result = useCase(incomingWithClearedArchivedAt)

        assertEquals(EditTransactionUseCase.Result.CannotEditArchivedEntry, result)
        assertNotNull(repository.getById("entry-1")?.archivedAt)
    }
}
