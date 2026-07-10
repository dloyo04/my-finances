package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Boundary coverage for [BalanceAlertService.classify]: CRITICAL below the minimum,
 * WARNING within the account's own configured ratio band, OK above it, and a `null`
 * short-circuit when alerting is disabled or no minimum is configured.
 */
class BalanceAlertServiceTest {

    private val usd = CurrencyCode("USD")
    private val service = BalanceAlertService()

    private fun account(
        minimumBalance: Money?,
        alertEnabled: Boolean,
        warningThresholdRatio: Double = 1.20,
    ) = Account(
        id = "acc-1",
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money.zero(usd),
        openingDate = LocalDate(2024, 1, 1),
        minimumBalance = minimumBalance,
        alertEnabled = alertEnabled,
        warningThresholdRatio = warningThresholdRatio,
    )

    private fun money(amount: Int) = Money(BigDecimal.fromInt(amount), usd)

    // Default 1.20 ratio boundaries
    @Test
    fun `balance below minimum is CRITICAL at default ratio`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.CRITICAL, service.classify(account, money(99)))
    }

    @Test
    fun `balance exactly at minimum is WARNING at default ratio`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.WARNING, service.classify(account, money(100)))
    }

    @Test
    fun `balance within the default ratio band is WARNING`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.WARNING, service.classify(account, money(110)))
    }

    @Test
    fun `balance exactly at the default ratio ceiling is WARNING`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.WARNING, service.classify(account, money(120)))
    }

    @Test
    fun `balance above the default ratio ceiling is OK`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.OK, service.classify(account, money(121)))
    }

    // Customized 1.50 ratio
    @Test
    fun `balance within a customized ratio band is WARNING`() {
        val account = account(minimumBalance = money(100), alertEnabled = true, warningThresholdRatio = 1.50)
        assertEquals(AlertLevel.WARNING, service.classify(account, money(130)))
    }

    @Test
    fun `balance above a customized ratio ceiling is OK`() {
        val account = account(minimumBalance = money(100), alertEnabled = true, warningThresholdRatio = 1.50)
        assertEquals(AlertLevel.OK, service.classify(account, money(151)))
    }

    // Short-circuit when disabled or unset, regardless of balance
    @Test
    fun `classify returns null when alertEnabled is false regardless of balance`() {
        val account = account(minimumBalance = money(100), alertEnabled = false)
        assertNull(service.classify(account, money(50)))
    }

    @Test
    fun `classify returns null when minimumBalance is unset regardless of balance`() {
        val account = account(minimumBalance = null, alertEnabled = true)
        assertNull(service.classify(account, money(50)))
    }

    // Negative-balance boundaries (realistic for credit-card-reserved accounts)
    @Test
    fun `negative current balance below a positive minimum is CRITICAL`() {
        val account = account(minimumBalance = money(100), alertEnabled = true)
        assertEquals(AlertLevel.CRITICAL, service.classify(account, money(-10)))
    }

    @Test
    fun `negative current balance above a negative minimum is OK`() {
        val account = account(minimumBalance = Money(BigDecimal.fromInt(-100), usd), alertEnabled = true)
        assertEquals(AlertLevel.OK, service.classify(account, money(-50)))
    }

    @Test
    fun `negative current balance below a negative minimum is CRITICAL`() {
        val account = account(minimumBalance = Money(BigDecimal.fromInt(-100), usd), alertEnabled = true)
        assertEquals(AlertLevel.CRITICAL, service.classify(account, Money(BigDecimal.fromInt(-150), usd)))
    }

    @Test
    fun `negative current balance exactly at a negative minimum is OK, not WARNING, because the ratio ceiling flips below the minimum`() {
        // With a negative minimumBalance, minimum * warningThresholdRatio (1.20) is MORE
        // negative than the minimum itself, so the WARNING band collapses to empty: any
        // balance at or above the minimum lands directly in OK.
        val account = account(minimumBalance = Money(BigDecimal.fromInt(-100), usd), alertEnabled = true)
        assertEquals(AlertLevel.OK, service.classify(account, Money(BigDecimal.fromInt(-100), usd)))
    }
}
