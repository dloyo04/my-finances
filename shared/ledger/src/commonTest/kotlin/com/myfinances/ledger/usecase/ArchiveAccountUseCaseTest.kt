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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ArchiveAccountUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String) = Account(
        id = id,
        name = "Account $id",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money(BigDecimal.fromInt(100), usd),
        openingDate = LocalDate(2024, 1, 1),
    )

    @Test
    fun `archiving one of several active accounts succeeds`() = runTest {
        val repository = FakeAccountRepository(listOf(account("acc-1"), account("acc-2")))
        val useCase = ArchiveAccountUseCase(repository)

        val result = useCase("acc-1")

        assertEquals(ArchiveAccountUseCase.Result.Archived, result)
        assertNotNull(repository.getById("acc-1")?.archivedAt)
    }

    @Test
    fun `archiving the last active account is rejected`() = runTest {
        val repository = FakeAccountRepository(listOf(account("acc-1")))
        val useCase = ArchiveAccountUseCase(repository)

        val result = useCase("acc-1")

        assertEquals(ArchiveAccountUseCase.Result.CannotArchiveLastActiveAccount, result)
        assertNull(repository.getById("acc-1")?.archivedAt)
    }
}
