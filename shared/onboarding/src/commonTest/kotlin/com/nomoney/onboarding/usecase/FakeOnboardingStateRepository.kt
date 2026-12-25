package com.nomoney.onboarding.usecase

import com.nomoney.money.CurrencyCode
import com.nomoney.onboarding.domain.OnboardingStateRepository

/**
 * In-memory fake of [OnboardingStateRepository] for [SetupUseCase] tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeOnboardingStateRepository(
    initialBaseCurrency: CurrencyCode? = null,
    initialSetupComplete: Boolean = false,
    private val throwOnPersistBaseCurrency: Throwable? = null,
    private val throwOnMarkComplete: Throwable? = null,
) : OnboardingStateRepository {

    private var baseCurrency: CurrencyCode? = initialBaseCurrency
    private var setupComplete: Boolean = initialSetupComplete

    override suspend fun getBaseCurrency(): CurrencyCode? = baseCurrency

    override suspend fun persistBaseCurrency(code: CurrencyCode) {
        throwOnPersistBaseCurrency?.let { throw it }
        baseCurrency = code
    }

    override suspend fun isSetupComplete(): Boolean = setupComplete

    override suspend fun markSetupComplete() {
        throwOnMarkComplete?.let { throw it }
        setupComplete = true
    }
}
