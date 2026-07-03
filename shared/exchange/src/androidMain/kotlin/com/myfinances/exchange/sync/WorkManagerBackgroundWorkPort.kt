package com.myfinances.exchange.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import java.util.concurrent.TimeUnit

/**
 * WorkManager-backed [BackgroundWorkPort]. Mirrors afvApp's
 * `WorkManagerBackgroundWorkPort` pattern.
 *
 * Periodic interval: every 12 hours. dolarapi.com's source rates (BCV,
 * Paralelo, EUR BCV) typically update at most once a day, so a 12h period
 * gives good freshness (comfortably inside [com.myfinances.exchange.domain.RateFreshnessLevel.FRESH]'s
 * <24h window) without polling more often than the data actually changes.
 * WorkManager's Android minimum periodic interval is 15 minutes — 12h is
 * nowhere near that floor.
 */
internal class WorkManagerBackgroundWorkPort(context: Context) : BackgroundWorkPort {

    companion object {
        const val PERIODIC_WORK_NAME = "exchange-rate-periodic-sync"
        const val IMMEDIATE_WORK_NAME = "exchange-rate-immediate-sync"
        private const val PERIODIC_INTERVAL_HOURS = 12L
    }

    private val workManager = WorkManager.getInstance(context)

    private val networkConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<ExchangeRateSyncWorker>(
            PERIODIC_INTERVAL_HOURS,
            TimeUnit.HOURS,
        )
            .setConstraints(networkConstraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    override fun cancelPeriodicSync() {
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    override fun requestImmediateSync() {
        val request = OneTimeWorkRequestBuilder<ExchangeRateSyncWorker>()
            .setConstraints(networkConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
