package com.myfinances.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Round-trip coverage for the balance-alert fields ([Account.minimumBalance],
 * [Account.alertEnabled], [Account.warningThresholdRatio]) handled by [Account.toEntity]
 * and [AccountEntity.toDomain].
 */
class AccountMapperTest {

    private val usd = CurrencyCode("USD")
    private val openingDate = LocalDate(2024, 1, 1)

    private fun account(
        minimumBalance: Money? = null,
        alertEnabled: Boolean = false,
        warningThresholdRatio: Double = 1.20,
    ) = Account(
        id = "acc-1",
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money(BigDecimal.fromInt(1000), usd),
        openingDate = openingDate,
        minimumBalance = minimumBalance,
        alertEnabled = alertEnabled,
        warningThresholdRatio = warningThresholdRatio,
    )

    @Test
    fun `toEntity flattens a null minimumBalance to null amount and currency columns`() {
        val entity = account().toEntity()
        assertNull(entity.minimumBalanceAmount)
        assertNull(entity.minimumBalanceCurrencyCode)
    }

    @Test
    fun `toEntity flattens a non-null minimumBalance to full-precision string columns`() {
        val entity = account(minimumBalance = Money(BigDecimal.fromInt(100), usd)).toEntity()
        assertEquals("100", entity.minimumBalanceAmount)
        assertEquals("USD", entity.minimumBalanceCurrencyCode)
    }

    @Test
    fun `toEntity maps alertEnabled and warningThresholdRatio directly`() {
        val entity = account(alertEnabled = true, warningThresholdRatio = 1.50).toEntity()
        assertTrue(entity.alertEnabled)
        assertEquals(1.50, entity.warningThresholdRatio)
    }

    @Test
    fun `toDomain rebuilds a null minimumBalance when both entity columns are null`() {
        val entity = account().toEntity()
        val domain = entity.toDomain()
        assertNull(domain.minimumBalance)
    }

    @Test
    fun `toDomain rebuilds minimumBalance from full-precision entity columns`() {
        val original = Money(BigDecimal.fromInt(100), usd)
        val entity = account(minimumBalance = original).toEntity()
        val domain = entity.toDomain()
        assertEquals(original, domain.minimumBalance)
    }

    @Test
    fun `toDomain rebuilds alertEnabled and warningThresholdRatio directly`() {
        val entity = account(alertEnabled = true, warningThresholdRatio = 1.50).toEntity()
        val domain = entity.toDomain()
        assertTrue(domain.alertEnabled)
        assertEquals(1.50, domain.warningThresholdRatio)
    }

    @Test
    fun `toDomain default alertEnabled is false when not set`() {
        val entity = account().toEntity()
        val domain = entity.toDomain()
        assertFalse(domain.alertEnabled)
    }

    @Test
    fun `toDomain fails loudly on a corrupt row with amount set but currency null`() {
        val entity = account(minimumBalance = Money(BigDecimal.fromInt(100), usd)).toEntity()
            .copy(minimumBalanceCurrencyCode = null)
        assertFailsWith<IllegalArgumentException> {
            entity.toDomain()
        }
    }
}
