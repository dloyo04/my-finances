package com.myfinances.onboarding.db

import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.OnboardingStateRepository

/**
 * Room-backed adapter for [OnboardingStateRepository], delegating to [OnboardingStateDao].
 *
 * Base currency and completion flag are separate writes on the same singleton row.
 * `persistBaseCurrency` and `markSetupComplete` delegate to [OnboardingStateDao]'s
 * `@Transaction`-wrapped read-modify-write methods, so each is an atomic partial update that
 * preserves the other column's value without racing a concurrent write to the same row.
 */
class RoomOnboardingStateRepository(
    private val onboardingStateDao: OnboardingStateDao,
) : OnboardingStateRepository {

    override suspend fun getBaseCurrency(): CurrencyCode? =
        onboardingStateDao.get()?.baseCurrency?.let { CurrencyCode(it) }

    override suspend fun persistBaseCurrency(code: CurrencyCode) {
        onboardingStateDao.persistBaseCurrency(code.value)
    }

    override suspend fun isSetupComplete(): Boolean =
        onboardingStateDao.get()?.firstRunComplete ?: false

    override suspend fun markSetupComplete() {
        onboardingStateDao.markSetupComplete()
    }
}
