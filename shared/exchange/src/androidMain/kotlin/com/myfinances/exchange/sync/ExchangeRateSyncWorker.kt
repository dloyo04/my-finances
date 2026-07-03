package com.myfinances.exchange.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * [CoroutineWorker] that runs [ExchangeRateSyncManager.sync] on the periodic
 * schedule (and for one-off immediate requests). Retries with WorkManager's
 * built-in exponential backoff, up to [MAX_ATTEMPTS] total attempts before
 * giving up (mirrors afvApp's `SdsPeriodicSyncWorker`).
 *
 * Resolves [ExchangeRateSyncManager] from the global Koin container via
 * [KoinComponent] — WorkManager instantiates workers through its default
 * `WorkerFactory` (reflection over the `(Context, WorkerParameters)`
 * constructor), so no custom `WorkerFactory` registration is needed as long
 * as Koin's global context is already started (it is, from
 * `MyFinancesApplication.onCreate`).
 */
class ExchangeRateSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    companion object {
        const val MAX_ATTEMPTS = 3
    }

    private val syncManager: ExchangeRateSyncManager by inject()

    override suspend fun doWork(): Result {
        val outcome = syncManager.sync()
        return outcome.fold(
            onSuccess = { Result.success() },
            onFailure = {
                if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
            },
        )
    }
}
