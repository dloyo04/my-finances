package com.myfinances.onboarding.db

import com.myfinances.money.CurrencyCode
import com.myfinances.onboarding.domain.OnboardingStateRepository

/**
 * Room-backed adapter for [OnboardingStateRepository], delegating to [OnboardingStateDao].
 *
 * Base currency and completion flag are separate writes on the same singleton row: each
 * write reads the current row first so it can preserve the other column's value, making
 * `persistBaseCurrency` and `markSetupComplete` independent partial updates rather than
 * clobbering each other.
 */
class RoomOnboardingStateRepository(
    private val onboardingStateDao: OnboardingStateDao,
) : OnboardingStateRepository {

    override suspend fun getBaseCurrency(): CurrencyCode? =
        onboardingStateDao.get()?.baseCurrency?.let { CurrencyCode(it) }

    override suspend fun persistBaseCurrency(code: CurrencyCode) {
        val existing = onboardingStateDao.get()
        onboardingStateDao.upsert(
            OnboardingStateEntity(
                baseCurrency = code.value,
                firstRunComplete = existing?.firstRunComplete ?: false,
            ),
        )
    }

    override suspend fun isSetupComplete(): Boolean =
        onboardingStateDao.get()?.firstRunComplete ?: false

    override suspend fun markSetupComplete() {
        val existing = onboardingStateDao.get()
        onboardingStateDao.upsert(
            OnboardingStateEntity(
                baseCurrency = existing?.baseCurrency,
                firstRunComplete = true,
            ),
        )
    }
}
