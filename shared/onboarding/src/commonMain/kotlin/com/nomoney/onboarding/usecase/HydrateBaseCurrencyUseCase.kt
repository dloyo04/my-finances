package com.nomoney.onboarding.usecase

import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.onboarding.domain.OnboardingStateRepository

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
