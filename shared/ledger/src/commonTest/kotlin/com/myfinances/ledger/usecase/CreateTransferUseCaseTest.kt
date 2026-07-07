package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class CreateTransferUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val occurredAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)

    private fun baseRequest(
        source: String = "acc-1",
        destination: String = "acc-2",
        amount: Money = Money(BigDecimal.parseString("50.00"), usd),
        destinationCurrency: CurrencyCode = usd,
        destinationAmount: Money? = null,
        rate: BigDecimal? = null,
    ) = TransferRequest(
        id = "transfer-1",
        sourceAccountId = source,
        destinationAccountId = destination,
        sourceAmount = amount,
        destinationCurrency = destinationCurrency,
        destinationAmount = destinationAmount,
        rate = rate,
        occurredAt = occurredAt,
        sourcePostingId = "post-src",
        destinationPostingId = "post-dst",
    )

    @Test
    fun `same-currency transfer creates two postings in the same currency`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(baseRequest())

        val created = assertIs<CreateTransferResult.Created>(result)
        assertEquals(2, created.entry.postings.size)
        assertEquals(setOf(usd), created.entry.postings.map { it.currency }.toSet())
        val sourcePosting = created.entry.postings.first { it.accountId == "acc-1" }
        val destinationPosting = created.entry.postings.first { it.accountId == "acc-2" }
        assertEquals(0, sourcePosting.amount.compareTo(BigDecimal.parseString("-50.00")))
        assertEquals(0, destinationPosting.amount.compareTo(BigDecimal.parseString("50.00")))
        assertNotNull(repository.getById("transfer-1"))
    }

    @Test
    fun `self-transfer is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(baseRequest(source = "acc-1", destination = "acc-1"))

        assertEquals(CreateTransferResult.SameAccount, result)
    }

    @Test
    fun `cross-currency transfer without rate or destination amount is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(baseRequest(destinationCurrency = ves))

        assertEquals(CreateTransferResult.MissingConversionInfo, result)
    }

    @Test
    fun `cross-currency transfer with explicit destination amount succeeds`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(
            baseRequest(
                destinationCurrency = ves,
                destinationAmount = Money(BigDecimal.parseString("1800.00"), ves),
            ),
        )

        val created = assertIs<CreateTransferResult.Created>(result)
        val destinationPosting = created.entry.postings.first { it.accountId == "acc-2" }
        assertEquals(0, destinationPosting.amount.compareTo(BigDecimal.parseString("1800.00")))
        assertEquals(ves, destinationPosting.currency)
    }

    @Test
    fun `cross-currency transfer with a rate computes the destination amount`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(
            baseRequest(
                destinationCurrency = ves,
                rate = BigDecimal.parseString("36.00"),
            ),
        )

        val created = assertIs<CreateTransferResult.Created>(result)
        val destinationPosting = created.entry.postings.first { it.accountId == "acc-2" }
        assertEquals(0, destinationPosting.amount.compareTo(BigDecimal.parseString("1800.00")))
        assertEquals(ves, destinationPosting.currency)
    }

    @Test
    fun `both transfer legs are written atomically via saveEntry`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        useCase(baseRequest())

        val stored = repository.getById("transfer-1")
        assertEquals(2, stored?.postings?.size)
    }

    @Test
    fun `transfer with zero amount is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(
            baseRequest().copy(
                sourceAmount = Money(BigDecimal.ZERO, usd)
            )
        )

        assertEquals(CreateTransferResult.InvalidAmount, result)
    }

    @Test
    fun `transfer with negative amount is rejected`() = runTest {
        val repository = FakeLedgerEntryRepository()
        val useCase = CreateTransferUseCase(repository)

        val result = useCase(
            baseRequest().copy(
                sourceAmount = Money(BigDecimal.parseString("-10.00"), usd)
            )
        )

        assertEquals(CreateTransferResult.InvalidAmount, result)
    }
}
