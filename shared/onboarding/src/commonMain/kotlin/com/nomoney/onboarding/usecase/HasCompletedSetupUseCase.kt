package com.nomoney.onboarding.usecase

import com.nomoney.onboarding.domain.OnboardingStateRepository

/**
 * Reports whether first-run setup has already been completed, without any side effects.
 *
 * Intended for startup/navigation logic deciding whether to show the onboarding flow.
 */
class HasCompletedSetupUseCase(
    private val onboardingStateRepository: OnboardingStateRepository,
) {
    suspend operator fun invoke(): Boolean = onboardingStateRepository.isSetupComplete()
}
