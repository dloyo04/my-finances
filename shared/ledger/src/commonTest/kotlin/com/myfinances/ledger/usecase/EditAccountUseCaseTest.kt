package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class EditAccountUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String = "acc-1", name: String = "Wallet", type: AccountType = AccountType.CASH) = Account(
        id = id,
        name = name,
        accountType = type,
        currency = usd,
        openingBalance = Money(BigDecimal.fromInt(100), usd),
        openingDate = LocalDate(2024, 1, 1),
    )

    @Test
    fun `editing an account updates name and type`() = runTest {
        val repository = FakeAccountRepository(listOf(account()))
        val useCase = EditAccountUseCase(repository)

        val result = useCase(
            accountId = "acc-1",
            name = "Main Savings",
            accountType = AccountType.SAVINGS,
        )

        assertEquals(EditAccountUseCase.Result.Updated, result)
        val updated = repository.getById("acc-1")!!
        assertEquals("Main Savings", updated.name)
        assertEquals(AccountType.SAVINGS, updated.accountType)
    }

    @Test
    fun `editing a nonexistent account returns AccountNotFound`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = EditAccountUseCase(repository)

        val result = useCase(
            accountId = "missing",
            name = "Main Savings",
            accountType = AccountType.SAVINGS,
        )

        assertEquals(EditAccountUseCase.Result.AccountNotFound, result)
    }

    @Test
    fun `editing with blank name returns BlankName`() = runTest {
        val repository = FakeAccountRepository(listOf(account()))
        val useCase = EditAccountUseCase(repository)

        val result = useCase(
            accountId = "acc-1",
            name = "   ",
            accountType = AccountType.SAVINGS,
        )

        assertEquals(EditAccountUseCase.Result.BlankName, result)
        val original = repository.getById("acc-1")!!
        assertEquals("Wallet", original.name)
    }
}
