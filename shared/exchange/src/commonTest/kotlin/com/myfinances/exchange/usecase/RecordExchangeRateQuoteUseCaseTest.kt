package com.myfinances.exchange.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RecordExchangeRateQuoteUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2024, 6, 1)

    @Test
    fun `recording a quote for an active source persists it`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        val result = useCase(
            id = "q1",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.parseString("38.10"),
            effectiveDate = date,
        )

        assertIs<RecordExchangeRateQuoteUseCase.Result.Recorded>(result)
        assertEquals(1, quoteRepository.getAllQuotes().first().size)
    }

    @Test
    fun `recording a same-day quote for the same pair overwrites the prior one`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        useCase(
            id = "q1",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.parseString("38.10"),
            effectiveDate = date,
        )
        useCase(
            id = "q2",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.parseString("39.00"),
            effectiveDate = date,
        )

        val quotes = quoteRepository.getAllQuotes().first()
        assertEquals(1, quotes.size)
        assertEquals(0, BigDecimal.parseString("39.00").compareTo(quotes.first().rate))
    }

    @Test
    fun `recording a quote for a missing source returns SourceNotFound`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository()
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        val result = useCase(
            id = "q1",
            sourceId = "missing",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.parseString("38.10"),
            effectiveDate = date,
        )

        assertEquals(RecordExchangeRateQuoteUseCase.Result.SourceNotFound, result)
    }

    @Test
    fun `recording a quote for an archived source returns ArchivedSource`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        sourceRepository.archive("bcv")
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        val result = useCase(
            id = "q1",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.parseString("38.10"),
            effectiveDate = date,
        )

        assertEquals(RecordExchangeRateQuoteUseCase.Result.ArchivedSource, result)
        assertEquals(0, quoteRepository.getAllQuotes().first().size)
    }

    @Test
    fun `recording a non-positive rate returns InvalidRate instead of throwing`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        val result = useCase(
            id = "q1",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.ZERO,
            effectiveDate = date,
        )

        assertEquals(RecordExchangeRateQuoteUseCase.Result.InvalidRate, result)
        assertEquals(0, quoteRepository.getAllQuotes().first().size)
    }

    @Test
    fun `recording a quote where base equals quote currency returns InvalidRate instead of throwing`() = runTest {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        val useCase = RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)

        val result = useCase(
            id = "q1",
            sourceId = "bcv",
            baseCurrency = usd,
            quoteCurrency = usd,
            rate = BigDecimal.ONE,
            effectiveDate = date,
        )

        assertEquals(RecordExchangeRateQuoteUseCase.Result.InvalidRate, result)
    }
}
