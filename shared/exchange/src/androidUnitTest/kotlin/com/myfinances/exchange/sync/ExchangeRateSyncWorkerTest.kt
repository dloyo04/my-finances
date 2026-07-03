package com.myfinances.exchange.sync

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.exchange.usecase.FakeExchangeRateQuoteRepository
import com.myfinances.exchange.usecase.FakeExchangeRateSourceRepository
import com.myfinances.exchange.usecase.RecordExchangeRateQuoteUseCase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertIs

/**
 * Robolectric test for [ExchangeRateSyncWorker.doWork]'s retry-with-backoff logic.
 *
 * Uses a real [ExchangeRateSyncManager] wired against hand-written fakes (network
 * always fails), so this exercises the actual failure -> retry/give-up decision instead
 * of a mocked manager.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExchangeRateSyncWorkerTest {

    private fun startTestKoin(networkPort: ExchangeRateNetworkPort) {
        val sourceRepository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "default-bcv", name = "BCV")),
        )
        val recordUseCase = RecordExchangeRateQuoteUseCase(sourceRepository, FakeExchangeRateQuoteRepository())
        val manager = ExchangeRateSyncManager(
            networkMonitor = FakeNetworkMonitor(connected = true),
            networkPort = networkPort,
            recordExchangeRateQuoteUseCase = recordUseCase,
        )
        startKoin {
            modules(module { single { manager } })
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    private fun buildWorker(attemptCount: Int): ExchangeRateSyncWorker =
        TestListenableWorkerBuilder<ExchangeRateSyncWorker>(ApplicationProvider.getApplicationContext())
            .setRunAttemptCount(attemptCount)
            .build()

    @Test
    fun `doWork retries on the first and second failed attempts`() = runTest {
        startTestKoin(FakeExchangeRateNetworkPort(failure = RuntimeException("boom")))

        val firstAttemptResult = buildWorker(attemptCount = 0).doWork()
        assertIs<ListenableWorker.Result.Retry>(firstAttemptResult)

        val secondAttemptResult = buildWorker(attemptCount = 1).doWork()
        assertIs<ListenableWorker.Result.Retry>(secondAttemptResult)
    }

    @Test
    fun `doWork gives up after the third failed attempt`() = runTest {
        startTestKoin(FakeExchangeRateNetworkPort(failure = RuntimeException("boom")))

        val thirdAttemptResult = buildWorker(attemptCount = 2).doWork()

        assertIs<ListenableWorker.Result.Failure>(thirdAttemptResult)
    }

    @Test
    fun `doWork succeeds when the sync manager succeeds`() = runTest {
        startTestKoin(FakeExchangeRateNetworkPort())

        val result = buildWorker(attemptCount = 0).doWork()

        assertIs<ListenableWorker.Result.Success>(result)
    }
}
