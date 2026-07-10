package com.myfinances.onboarding.domain

import com.myfinances.money.CurrencyCode

/**
 * Port (interface) for persisting and retrieving onboarding's first-run state.
 *
 * This boundary lives in the domain layer, free of any framework dependency; the
 * Room-backed adapter (`RoomOnboardingStateRepository`) implements it in the data layer.
 */
interface OnboardingStateRepository {

    /** Returns the persisted base currency, or null if it has not been set yet. */
    suspend fun getBaseCurrency(): CurrencyCode?

    /** Persists the base currency, overwriting any previously persisted value. */
    suspend fun persistBaseCurrency(code: CurrencyCode)

    /** Returns whether first-run setup has already been completed. */
    suspend fun isSetupComplete(): Boolean

    /** Marks first-run setup as complete. */
    suspend fun markSetupComplete()
}
