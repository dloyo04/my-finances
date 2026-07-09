package com.myfinances.onboarding.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SetupInputTest {

    private val account = FirstAccountInput(
        id = "account-1",
        name = "Checking",
        accountType = AccountType.BANK,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.ZERO, CurrencyCode("USD")),
        openingDate = LocalDate(2026, 1, 1),
    )

    @Test
    fun `SetupInput without an income source defaults incomeSource to null`() {
        val input = SetupInput(account = account, baseCurrency = CurrencyCode("USD"))

        assertNull(input.incomeSource)
    }

    @Test
    fun `SetupInput with an income source carries it through`() {
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")

        val input = SetupInput(
            account = account,
            baseCurrency = CurrencyCode("USD"),
            incomeSource = incomeSource,
        )

        assertEquals(incomeSource, input.incomeSource)
    }

    @Test
    fun `SetupInput instances with the same values are equal`() {
        val first = SetupInput(account = account, baseCurrency = CurrencyCode("USD"))
        val second = SetupInput(account = account, baseCurrency = CurrencyCode("USD"))

        assertEquals(first, second)
    }
}
