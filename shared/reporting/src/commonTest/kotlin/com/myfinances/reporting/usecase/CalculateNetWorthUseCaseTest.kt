package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import com.myfinances.reporting.domain.NetWorthService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalculateNetWorthUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val onDate = LocalDate(2026, 7, 8)
    private val sourceId = "default-bcv"

    private fun account(id: String, name: String, opening: String, currency: CurrencyCode = usd, archived: Boolean = false) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = currency,
        openingBalance = Money(BigDecimal.parseString(opening), currency),
        openingDate = LocalDate(2025, 1, 1),
        archivedAt = if (archived) Clock.System.now() else null,
    )

    private class FakeExchangeRateQuoteRepository(
        private val quotes: List<ExchangeRateQuote>,
    ) : ExchangeRateQuoteRepository {
        override suspend fun upsert(quote: ExchangeRateQuote) = error("not used in this test")
        override fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuote>> = flowOf(quotes)
        override fun getAllQuotes(): Flow<List<ExchangeRateQuote>> = flowOf(quotes)
    }

    @Test
    fun `fetches live accounts and quotes then feeds the pure net worth calculation`() = runTest {
        val accountRepository: AccountRepository = FakeAccountRepository(
            listOf(
                account("acc-1", "Checking", "2000"),
                account("acc-2", "EUR Savings", "500", currency = eur),
                account("acc-3", "Old Wallet", "1000", archived = true),
            ),
        )
        val ledgerEntryRepository: LedgerEntryRepository = FakeLedgerEntryRepository()
        val exchangeRateQuoteRepository = FakeExchangeRateQuoteRepository(
            listOf(
                ExchangeRateQuote(
                    id = "q1",
                    sourceId = sourceId,
                    baseCurrency = eur,
                    quoteCurrency = usd,
                    rate = BigDecimal.parseString("1.08"),
                    effectiveDate = onDate,
                ),
            ),
        )
        val useCase = CalculateNetWorthUseCase(
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            exchangeRateQuoteRepository = exchangeRateQuoteRepository,
            netWorthService = NetWorthService(exchangeRateService = ExchangeRateService()),
        )

        val result = useCase(sourceId = sourceId, onDate = onDate)

        assertEquals(Money(BigDecimal.parseString("2540"), usd), result.total)
        assertTrue(result.contributions.none { it.accountId == "acc-3" })
    }
}
