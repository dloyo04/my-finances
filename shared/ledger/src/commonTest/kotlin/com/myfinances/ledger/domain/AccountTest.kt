package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountTest {

    private val usd = CurrencyCode("USD")
    private val openingDate = LocalDate(2024, 1, 1)
    private val openingBalance = Money(BigDecimal.fromInt(1000), usd)
    private val zeroBalance = Money.zero(usd)

    // R-ACC-01: name must be non-empty
    @Test
    fun `creating account with empty name throws`() {
        assertFailsWith<IllegalArgumentException> {
            Account(
                id = "1",
                name = "",
                accountType = AccountType.CASH,
                currency = usd,
                openingBalance = openingBalance,
                openingDate = openingDate,
            )
        }
    }

    @Test
    fun `creating account with blank name throws`() {
        assertFailsWith<IllegalArgumentException> {
            Account(
                id = "1",
                name = "   ",
                accountType = AccountType.CASH,
                currency = usd,
                openingBalance = openingBalance,
                openingDate = openingDate,
            )
        }
    }

    @Test
    fun `creating account with valid name succeeds`() {
        val account = Account(
            id = "1",
            name = "Wallet",
            accountType = AccountType.CASH,
            currency = usd,
            openingBalance = openingBalance,
            openingDate = openingDate,
        )
        assertEquals("Wallet", account.name)
    }

    // R-ACC-01 / R-ACC-08: openingBalance >= 0
    @Test
    fun `creating account with negative opening balance throws`() {
        assertFailsWith<IllegalArgumentException> {
            Account(
                id = "1",
                name = "Wallet",
                accountType = AccountType.CASH,
                currency = usd,
                openingBalance = Money(BigDecimal.fromInt(-1), usd),
                openingDate = openingDate,
            )
        }
    }

    @Test
    fun `creating account with zero opening balance is allowed`() {
        val account = Account(
            id = "1",
            name = "Wallet",
            accountType = AccountType.CASH,
            currency = usd,
            openingBalance = zeroBalance,
            openingDate = openingDate,
        )
        assertEquals(zeroBalance, account.openingBalance)
    }

    // R-ACC-02 / R-ACC-07: isLiquid derivation
    @Test
    fun `cash account is liquid`() {
        val account = account(AccountType.CASH)
        assertTrue(account.isLiquid)
    }

    @Test
    fun `bank account is liquid`() {
        val account = account(AccountType.BANK)
        assertTrue(account.isLiquid)
    }

    @Test
    fun `savings account is liquid`() {
        val account = account(AccountType.SAVINGS)
        assertTrue(account.isLiquid)
    }

    @Test
    fun `credit_card_reserved account is NOT liquid`() {
        val account = account(AccountType.CREDIT_CARD_RESERVED)
        assertFalse(account.isLiquid)
    }

    // R-V2-02: v2 fields present and nullable
    @Test
    fun `v2 fields default to null`() {
        val account = account(AccountType.CASH)
        assertNull(account.v2BankInstitutionId)
        assertNull(account.v2BankAccountId)
    }

    @Test
    fun `v2 fields can be set`() {
        val account = account(AccountType.BANK).copy(
            v2BankInstitutionId = "inst-123",
            v2BankAccountId = "acct-456",
        )
        assertEquals("inst-123", account.v2BankInstitutionId)
        assertEquals("acct-456", account.v2BankAccountId)
    }

    // archivedAt defaults to null
    @Test
    fun `archivedAt defaults to null (active account)`() {
        val account = account(AccountType.CASH)
        assertNull(account.archivedAt)
    }

    // All four AccountType values exist (R-ACC-02)
    @Test
    fun `all four account types exist`() {
        val types = AccountType.entries
        assertTrue(AccountType.CASH in types)
        assertTrue(AccountType.BANK in types)
        assertTrue(AccountType.SAVINGS in types)
        assertTrue(AccountType.CREDIT_CARD_RESERVED in types)
    }

    // Balance-alert fields: defaults
    @Test
    fun `balance-alert fields default to disabled and unset`() {
        val account = account(AccountType.CASH)
        assertNull(account.minimumBalance)
        assertFalse(account.alertEnabled)
        assertEquals(1.20, account.warningThresholdRatio)
    }

    @Test
    fun `balance-alert fields can be set`() {
        val account = account(AccountType.BANK).copy(
            minimumBalance = Money(BigDecimal.fromInt(100), usd),
            alertEnabled = true,
            warningThresholdRatio = 1.50,
        )
        assertEquals(Money(BigDecimal.fromInt(100), usd), account.minimumBalance)
        assertTrue(account.alertEnabled)
        assertEquals(1.50, account.warningThresholdRatio)
    }

    // warningThresholdRatio invariant: must be strictly > 1.0
    @Test
    fun `creating account with warningThresholdRatio of exactly 1_0 throws`() {
        assertFailsWith<IllegalArgumentException> {
            account(AccountType.CASH).copy(warningThresholdRatio = 1.0)
        }
    }

    @Test
    fun `creating account with warningThresholdRatio below 1_0 throws`() {
        assertFailsWith<IllegalArgumentException> {
            account(AccountType.CASH).copy(warningThresholdRatio = 0.5)
        }
    }

    @Test
    fun `creating account with warningThresholdRatio above 1_0 succeeds`() {
        val account = account(AccountType.CASH).copy(warningThresholdRatio = 1.20)
        assertEquals(1.20, account.warningThresholdRatio)
    }

    // minimumBalance currency invariant: must match the account's own currency
    @Test
    fun `creating account with minimumBalance in a different currency throws`() {
        val eur = CurrencyCode("EUR")
        assertFailsWith<IllegalArgumentException> {
            account(AccountType.CASH).copy(minimumBalance = Money(BigDecimal.fromInt(100), eur))
        }
    }

    @Test
    fun `creating account with minimumBalance in the same currency succeeds`() {
        val minimumBalance = Money(BigDecimal.fromInt(100), usd)
        val account = account(AccountType.CASH).copy(minimumBalance = minimumBalance)
        assertEquals(minimumBalance, account.minimumBalance)
    }

    // Helper
    private fun account(type: AccountType) = Account(
        id = "1",
        name = "Test Account",
        accountType = type,
        currency = usd,
        openingBalance = openingBalance,
        openingDate = openingDate,
    )
}
