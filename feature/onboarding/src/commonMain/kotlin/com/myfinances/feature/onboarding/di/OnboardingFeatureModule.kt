package com.myfinances.feature.onboarding.di

import com.myfinances.feature.onboarding.OnboardingViewModel
import com.myfinances.onboarding.usecase.SetupUseCase
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin module for the onboarding feature.
 *
 * It lives here rather than in the composition root for the same reason every
 * `:shared:*` capability owns its own `di/`: a module that declares what it needs
 * can be loaded by a second platform without that platform re-deriving the
 * wiring. The app still decides WHICH modules to load — it just no longer has to
 * know how this one is built.
 *
 * The `SetupUseCase` is adapted to the ViewModel's own `RunSetup` function type
 * at this boundary. That indirection is the reason the state holder's tests need
 * no database: the seam is declared by the consumer, and this is the one place
 * that has to know what fills it.
 */
val onboardingFeatureModule = module {
    viewModel {
        val setup: SetupUseCase = get()
        OnboardingViewModel(runSetup = { input -> setup(input) })
    }
}
