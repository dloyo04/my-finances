package com.myfinances.onboarding.di

import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.onboarding.db.OnboardingDatabase
import com.myfinances.onboarding.db.RoomOnboardingStateRepository
import com.myfinances.onboarding.domain.OnboardingStateRepository
import com.myfinances.onboarding.usecase.HasCompletedSetupUseCase
import com.myfinances.onboarding.usecase.HydrateBaseCurrencyUseCase
import com.myfinances.onboarding.usecase.SetupUseCase
import org.koin.dsl.module

/**
 * Koin module for the onboarding capability.
 *
 * Wires the Room-backed repository adapter against the [OnboardingDatabase] singleton, which
 * is provided by the platform-specific factory (see androidMain `onboardingAndroidModule`).
 * Also wires the onboarding use cases, which compose their own repository above alongside
 * ports and use cases already bound by the ledger, categorization, and sources capability
 * modules — those cross-module dependencies are resolved by Koin as long as every capability
 * module is loaded together at app startup.
 *
 * [BaseCurrencyConfig] is the shared runtime holder for the app's base currency; it is bound
 * here as a singleton because onboarding is currently its only consumer, so a re-run of the
 * hydration step and every other reader resolve the same instance.
 */
val onboardingModule = module {
    single { BaseCurrencyConfig() }
    single<OnboardingStateRepository> {
        RoomOnboardingStateRepository(get<OnboardingDatabase>().onboardingStateDao())
    }

    factory {
        SetupUseCase(
            categoryTreeSeeder = get(),
            createAccountUseCase = get(),
            accountRepository = get(),
            createIncomeSourceUseCase = get(),
            incomeSourceRepository = get(),
            onboardingStateRepository = get(),
        )
    }
    factory { HasCompletedSetupUseCase(get()) }
    factory { HydrateBaseCurrencyUseCase(get(), get()) }
}
