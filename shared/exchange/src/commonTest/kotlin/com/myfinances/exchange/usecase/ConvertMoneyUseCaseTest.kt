package com.myfinances.exchange.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ConvertMoneyUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2024, 6, 1)

    @Test
    fun `converting with an available quote returns the converted amount`() = runTest {
        val quoteRepository = FakeExchangeRateQuoteRepository(
            listOf(
                ExchangeRateQuote(
                    id = "q1",
                    sourceId = "paralelo",
                    baseCurrency = usd,
                    quoteCurrency = ves,
                    rate = BigDecimal.parseString("51.20"),
                    effectiveDate = date,
                ),
            ),
        )
        val useCase = ConvertMoneyUseCase(quoteRepository, ExchangeRateService())

        val result = useCase(
            money = Money(BigDecimal.parseString("100"), usd),
            toCurrency = ves,
            sourceId = "paralelo",
            onDate = date,
        )

        val converted = assertIs<ConvertMoneyUseCase.Result.Converted>(result)
        assertEquals(ves, converted.money.currency)
        assertEquals(0, BigDecimal.parseString("5120").compareTo(converted.money.amount))
    }

    @Test
    fun `converting with no available quote returns NoRateAvailable instead of throwing`() = runTest {
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = ConvertMoneyUseCase(quoteRepository, ExchangeRateService())

        val result = useCase(
            money = Money(BigDecimal.parseString("100"), usd),
            toCurrency = ves,
            sourceId = "paralelo",
            onDate = date,
        )

        assertEquals(ConvertMoneyUseCase.Result.NoRateAvailable, result)
    }

    @Test
    fun `converting to same currency returns the same money without querying quotes`() = runTest {
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = ConvertMoneyUseCase(quoteRepository, ExchangeRateService())

        val result = useCase(
            money = Money(BigDecimal.parseString("100"), usd),
            toCurrency = usd,
            sourceId = "any",
            onDate = date,
        )

        val converted = assertIs<ConvertMoneyUseCase.Result.Converted>(result)
        assertEquals(usd, converted.money.currency)
        assertEquals(0, BigDecimal.parseString("100").compareTo(converted.money.amount))
    }
}
