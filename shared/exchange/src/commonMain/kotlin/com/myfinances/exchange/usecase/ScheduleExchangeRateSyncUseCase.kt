package com.myfinances.exchange.usecase

import com.myfinances.exchange.sync.BackgroundWorkPort

/**
 * Schedules the periodic exchange-rate sync background job.
 *
 * Intended to be called once at app startup (mirrors afvApp's
 * `ScheduleAutoSyncUseCase`). Idempotent — scheduling an already-scheduled
 * periodic job is a no-op at the WorkManager layer (`KEEP` policy).
 */
class ScheduleExchangeRateSyncUseCase(
    private val backgroundWorkPort: BackgroundWorkPort,
) {
    operator fun invoke() {
        backgroundWorkPort.schedulePeriodicSync()
    }
}
