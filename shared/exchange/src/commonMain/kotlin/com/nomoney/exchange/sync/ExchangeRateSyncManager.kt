package com.nomoney.exchange.sync

import com.nomoney.exchange.domain.ExchangeRateSourceSeeder
import com.nomoney.exchange.usecase.RecordExchangeRateQuoteUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Thrown by [ExchangeRateSyncManager.sync] when there is no connectivity to sync over. */
class NoConnectivityException : Exception("No network connectivity available for exchange-rate sync")

/**
 * Single entry point for exchange-rate synchronization against the remote
 * source (dolarapi.com), adapted from afvApp's `LocalSyncManager` pattern.
 *
 * - [sync] respects connectivity — used by the periodic worker and the
 *   connectivity-restored trigger.
 * - [requestImmediateSync] bypasses the connectivity check — intended for a
 *   future manual "refresh now" UI action (WorkManager's `requestImmediateSync`
 *   already only enqueues when constraints are met, but this method exists for
 *   direct/manual callers that want to try regardless).
 *
 * Both funnel through the same single-flight routine: if a sync is already in
 * progress, a second concurrent caller does NOT trigger a second network
 * fetch + write — it coalesces onto the in-flight call's result. This is what
 * actually prevents the periodic worker and a manual/connectivity-triggered
 * sync from double-writing, as opposed to merely serializing them behind a
 * lock (which would still perform the network+write phase twice).
 */
@OptIn(ExperimentalUuidApi::class)
class ExchangeRateSyncManager(
    private val networkMonitor: NetworkMonitor,
    private val networkPort: ExchangeRateNetworkPort,
    private val recordExchangeRateQuoteUseCase: RecordExchangeRateQuoteUseCase,
    private val idFactory: () -> String = { Uuid.random().toString() },
    private val sourceSeeder: ExchangeRateSourceSeeder? = null,
) {

    private val mutex = Mutex()
    private var inFlight: CompletableDeferred<Result<Unit>>? = null

    /** Syncs only if connectivity is available; returns [NoConnectivityException] failure otherwise. */
    suspend fun sync(): Result<Unit> {
        if (!networkMonitor.isConnected()) return Result.failure(NoConnectivityException())
        return runSingleFlight()
    }

    /** Syncs unconditionally, bypassing the connectivity check. */
    suspend fun requestImmediateSync(): Result<Unit> = runSingleFlight()

    private suspend fun runSingleFlight(): Result<Unit> {
        val (deferred, isOwner) = mutex.withLock {
            val existing = inFlight
            if (existing != null) {
                existing to false
            } else {
                val new = CompletableDeferred<Result<Unit>>()
                inFlight = new
                new to true
            }
        }

        if (isOwner) {
            val outcome = performSync()
            mutex.withLock { inFlight = null }
            deferred.complete(outcome)
        }

        return deferred.await()
    }

    private suspend fun performSync(): Result<Unit> = runCatching {
        sourceSeeder?.seedIfEmpty()
        val fetched = networkPort.fetchQuotes().getOrThrow()
        fetched.forEach { quote ->
            recordExchangeRateQuoteUseCase(
                id = idFactory(),
                sourceId = quote.sourceId,
                baseCurrency = quote.baseCurrency,
                quoteCurrency = quote.quoteCurrency,
                rate = quote.rate,
                effectiveDate = quote.effectiveDate,
                actualSourceId = quote.actualSourceId,
                verifiedAt = quote.verifiedAt,
            )
        }
    }
}
