package com.myfinances.exchange.sync

import kotlinx.coroutines.delay

/**
 * Hand-written fake of [ExchangeRateNetworkPort] for [ExchangeRateSyncManager] tests.
 *
 * Tracks how many times [fetchQuotes] actually ran its body (the network+parse phase),
 * so tests can assert single-flight coalescing prevents duplicate fetches. An optional
 * [delayMillis] lets a test force two concurrent callers to overlap.
 *
 * Test-only, single-threaded (`runTest`'s cooperative dispatcher) — a plain `var` counter
 * is safe here; no real multi-threading is involved.
 */
class FakeExchangeRateNetworkPort(
    private val quotesToReturn: List<FetchedQuote> = emptyList(),
    private val delayMillis: Long = 0,
    private val failure: Throwable? = null,
) : ExchangeRateNetworkPort {

    var fetchCount: Int = 0
        private set

    override suspend fun fetchQuotes(): Result<List<FetchedQuote>> {
        fetchCount++
        if (delayMillis > 0) delay(delayMillis)
        failure?.let { return Result.failure(it) }
        return Result.success(quotesToReturn)
    }
}
