package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BalanceServiceTest {

    private val usd = CurrencyCode("USD")
    private val now = Instant.fromEpochSeconds(1_700_000_000L)
    private val openingDate = LocalDate(2024, 1, 1)
    private val accountId = "acc-1"
    private val accountId2 = "acc-2"

    private val account = Account(
        id = accountId,
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money(BigDecimal.fromInt(1000), usd),
        openingDate = openingDate,
    )

    private val zeroAccount = Account(
        id = accountId,
        name = "Empty",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money.zero(usd),
        openingDate = openingDate,
    )

    private val service = BalanceService()

    // R-ACC-08 / R2: empty postings => opening balance
    @Test
    fun `empty postings returns opening balance`() {
        val balance = service.calculateBalance(account, emptyList())
        assertEquals(account.openingBalance, balance)
    }

    // income adds to balance
    @Test
    fun `income posting adds to opening balance`() {
        val postings = listOf(posting(accountId, BigDecimal.fromInt(500)))
        val balance = service.calculateBalance(account, postings)
        assertEquals(Money(BigDecimal.fromInt(1500), usd), balance)
    }

    // expense subtracts from balance
    @Test
    fun `expense posting subtracts from opening balance`() {
        val postings = listOf(posting(accountId, BigDecimal.fromInt(-300)))
        val balance = service.calculateBalance(account, postings)
        assertEquals(Money(BigDecimal.fromInt(700), usd), balance)
    }

    // multiple postings are summed
    @Test
    fun `multiple postings are summed correctly`() {
        val postings = listOf(
            posting(accountId, BigDecimal.fromInt(200)),
            posting(accountId, BigDecimal.fromInt(-50)),
            posting(accountId, BigDecimal.fromInt(300)),
        )
        val balance = service.calculateBalance(account, postings)
        // 1000 + 200 - 50 + 300 = 1450
        assertEquals(Money(BigDecimal.fromInt(1450), usd), balance)
    }

    // transfer debit leg reduces balance; credit leg on OTHER account not counted
    @Test
    fun `only postings for the target account are included (transfer legs)`() {
        // Transfer: -400 from acc-1, +400 to acc-2
        val postings = listOf(
            posting(accountId, BigDecimal.fromInt(-400)),   // debit leg for acc-1
            posting(accountId2, BigDecimal.fromInt(400)),  // credit leg for acc-2, irrelevant here
        )
        val balance = service.calculateBalance(account, postings)
        // 1000 - 400 = 600 (only postings for accountId = acc-1 counted)
        assertEquals(Money(BigDecimal.fromInt(600), usd), balance)
    }

    // archived entries excluded (R-ACC-08 note in design: "NOT archived")
    @Test
    fun `postings of archived entries are excluded`() {
        val activePosting = posting(accountId, BigDecimal.fromInt(200))
        val archivedPosting = posting(accountId, BigDecimal.fromInt(999), isArchived = true)

        val balance = service.calculateBalance(account, listOf(activePosting, archivedPosting))
        // 1000 + 200 = 1200; the 999 is archived so excluded
        assertEquals(Money(BigDecimal.fromInt(1200), usd), balance)
    }

    // zero opening balance with no postings = zero
    @Test
    fun `zero opening balance with empty postings returns zero`() {
        val balance = service.calculateBalance(zeroAccount, emptyList())
        assertEquals(Money.zero(usd), balance)
    }

    // balance for different account posts is isolated (CUR-S2 partial)
    @Test
    fun `postings for different accounts are excluded from balance`() {
        val postings = listOf(
            posting(accountId2, BigDecimal.fromInt(9999)), // belongs to a different account
        )
        val balance = service.calculateBalance(account, postings)
        // only opening balance, other account's posting not included
        assertEquals(account.openingBalance, balance)
    }

    // -------------------------------------------------------------------------
    // Helpers — PostingWithArchiveFlag wraps Posting + archived info from entry
    // -------------------------------------------------------------------------

    /**
     * Helper that creates a [PostingWithArchiveFlag] for tests.
     */
    private fun posting(
        accountId: String,
        amount: BigDecimal,
        isArchived: Boolean = false,
    ) = PostingWithArchiveFlag(
        posting = Posting(
            id = "p-${accountId}-${amount.toStringExpanded()}",
            ledgerEntryId = "e-test",
            accountId = accountId,
            amount = amount,
            currency = usd,
        ),
        entryIsArchived = isArchived,
    )

    @Test
    fun `posting with mismatched currency throws IllegalArgumentException`() {
        val postings = listOf(
            PostingWithArchiveFlag(
                posting = Posting(
                    id = "p-mismatch",
                    ledgerEntryId = "e-test",
                    accountId = account.id,
                    amount = BigDecimal.fromInt(10),
                    currency = CurrencyCode("VES"),
                ),
                entryIsArchived = false,
            )
        )
        assertFailsWith<IllegalArgumentException> {
            service.calculateBalance(account, postings)
        }
    }
}
