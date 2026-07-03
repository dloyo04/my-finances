package com.myfinances.exchange.sync

/**
 * Port over the platform's background-work scheduler (WorkManager on Android).
 *
 * Mirrors afvApp's `BackgroundWorkPort` pattern: commonMain schedules/cancels
 * periodic work and requests immediate one-off work through this interface,
 * without knowing WorkManager exists.
 */
interface BackgroundWorkPort {

    /** Schedules (or re-schedules, idempotently) the periodic exchange-rate sync. */
    fun schedulePeriodicSync()

    /** Cancels the periodic exchange-rate sync, if scheduled. */
    fun cancelPeriodicSync()

    /** Enqueues a one-off immediate sync, independent of the periodic schedule. */
    fun requestImmediateSync()
}
