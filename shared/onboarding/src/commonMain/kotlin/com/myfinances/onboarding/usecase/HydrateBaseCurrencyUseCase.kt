package com.myfinances.onboarding.usecase

import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.onboarding.domain.OnboardingStateRepository

/**
 * Applies the persisted base currency to the runtime holder used across the app.
 *
 * If no base currency has been persisted yet, the runtime holder is left unchanged.
 */
class HydrateBaseCurrencyUseCase(
    private val onboardingStateRepository: OnboardingStateRepository,
    private val baseCurrencyConfig: BaseCurrencyConfig,
) {
    suspend operator fun invoke() {
        onboardingStateRepository.getBaseCurrency()?.let { baseCurrencyConfig.baseCurrency = it }
    }
}
