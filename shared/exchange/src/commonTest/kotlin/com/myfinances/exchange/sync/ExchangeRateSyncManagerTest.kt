package com.myfinances.exchange.sync

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.exchange.usecase.FakeExchangeRateQuoteRepository
import com.myfinances.exchange.usecase.FakeExchangeRateSourceRepository
import com.myfinances.exchange.usecase.RecordExchangeRateQuoteUseCase
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ExchangeRateSyncManagerTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2024, 6, 1)

    private fun recordUseCase(): RecordExchangeRateQuoteUseCase {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "default-bcv", name = "BCV")),
        )
        val quoteRepository = FakeExchangeRateQuoteRepository()
        return RecordExchangeRateQuoteUseCase(sourceRepository, quoteRepository)
    }

    private fun fetchedQuote() = FetchedQuote(
        sourceId = "default-bcv",
        baseCurrency = usd,
        quoteCurrency = ves,
        rate = BigDecimal.parseString("38.10"),
        effectiveDate = date,
    )

    @Test
    fun `sync fails with NoConnectivityException when offline and does not touch the network`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = false)
        val networkPort = FakeExchangeRateNetworkPort(listOf(fetchedQuote()))
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val result = manager.sync()

        assertTrue(result.isFailure)
        assertIs<NoConnectivityException>(result.exceptionOrNull())
        assertEquals(0, networkPort.fetchCount)
    }

    @Test
    fun `sync succeeds and records quotes when connected`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = true)
        val networkPort = FakeExchangeRateNetworkPort(listOf(fetchedQuote()))
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val result = manager.sync()

        assertTrue(result.isSuccess)
        assertEquals(1, networkPort.fetchCount)
    }

    @Test
    fun `requestImmediateSync bypasses connectivity check`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = false)
        val networkPort = FakeExchangeRateNetworkPort(listOf(fetchedQuote()))
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val result = manager.requestImmediateSync()

        assertTrue(result.isSuccess)
        assertEquals(1, networkPort.fetchCount)
    }

    @Test
    fun `two concurrent syncs coalesce into a single network fetch`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = true)
        val networkPort = FakeExchangeRateNetworkPort(listOf(fetchedQuote()), delayMillis = 50)
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val first = async { manager.sync() }
        val second = async { manager.requestImmediateSync() }
        val results = awaitAll(first, second)

        assertTrue(results.all { it.isSuccess })
        assertEquals(1, networkPort.fetchCount, "expected only the first caller to perform the network+write phase")
    }

    @Test
    fun `sync failure from the network port is propagated as a Result failure`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = true)
        val boom = RuntimeException("boom")
        val networkPort = FakeExchangeRateNetworkPort(failure = boom)
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val result = manager.sync()

        assertTrue(result.isFailure)
        assertEquals(boom, result.exceptionOrNull())
    }

    @Test
    fun `a sync after a prior sync completed triggers a new network fetch`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = true)
        val networkPort = FakeExchangeRateNetworkPort(listOf(fetchedQuote()))
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        manager.sync()
        manager.sync()

        assertEquals(2, networkPort.fetchCount)
    }

    @Test
    fun `when first sync fails the concurrent caller receives the same failure`() = runTest {
        val networkMonitor = FakeNetworkMonitor(connected = true)
        val networkPort = FakeExchangeRateNetworkPort(failure = RuntimeException("network error"), delayMillis = 50)
        val manager = ExchangeRateSyncManager(networkMonitor, networkPort, recordUseCase())

        val first = async { manager.sync() }
        val second = async { manager.sync() }
        val results = awaitAll(first, second)

        assertTrue(results.all { it.isFailure }, "Expected both results to be failures")
        assertEquals(1, networkPort.fetchCount, "Expected only 1 fetch count since the call should be coalesced")
    }
}
