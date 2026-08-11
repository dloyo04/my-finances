package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeCategoryRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import com.myfinances.reporting.domain.TransactionDetailService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetTransactionDetailUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String, name: String) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = usd,
        openingBalance = Money(BigDecimal.ZERO, usd),
        openingDate = LocalDate(2025, 1, 1),
    )

    private fun expenseEntry(id: String, accountId: String, archivedAt: Instant? = null) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString("-20"), currency = usd),
        ),
        occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        archivedAt = archivedAt,
    )

    private fun useCase(accounts: List<Account>, entries: List<LedgerEntry>): GetTransactionDetailUseCase {
        val accountRepository: AccountRepository = FakeAccountRepository(accounts)
        val ledgerEntryRepository: LedgerEntryRepository = FakeLedgerEntryRepository(entries)
        val categoryRepository = FakeCategoryRepository()
        return GetTransactionDetailUseCase(
            ledgerEntryRepository = ledgerEntryRepository,
            accountRepository = accountRepository,
            categoryRepository = categoryRepository,
            transactionDetailService = TransactionDetailService(),
        )
    }

    @Test
    fun `an unknown entry id returns null`() = runTest {
        val useCase = useCase(accounts = emptyList(), entries = emptyList())

        val detail = useCase("does-not-exist")

        assertNull(detail)
    }

    @Test
    fun `an archived entry returns a full detail with archivedAt set never a not-found result`() = runTest {
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            entries = listOf(expenseEntry("e1", "acc-1", archivedAt = Instant.parse("2026-01-06T00:00:00Z"))),
        )

        val detail = useCase("e1")

        assertNotNull(detail)
        assertEquals(Instant.parse("2026-01-06T00:00:00Z"), detail.archivedAt)
    }

    @Test
    fun `an active entry returns a full detail with archivedAt null`() = runTest {
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            entries = listOf(expenseEntry("e1", "acc-1")),
        )

        val detail = useCase("e1")

        assertNotNull(detail)
        assertNull(detail.archivedAt)
    }
}
