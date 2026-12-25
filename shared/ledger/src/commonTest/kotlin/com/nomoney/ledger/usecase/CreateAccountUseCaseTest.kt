package com.nomoney.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateAccountUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String = "acc-1") = Account(
        id = id,
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money(BigDecimal.fromInt(100), usd),
        openingDate = LocalDate(2024, 1, 1),
    )

    @Test
    fun `creating an account persists it in the repository`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = CreateAccountUseCase(repository)

        useCase(account())

        assertEquals(account(), repository.getById("acc-1"))
    }
}
