package com.myfinances.onboarding.di

import com.myfinances.onboarding.db.OnboardingDatabase
import com.myfinances.onboarding.db.createOnboardingDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [OnboardingDatabase] using the platform context.
 *
 * This is separated from the common [com.myfinances.onboarding.di.onboardingModule] because
 * Room requires an Android Context to locate the database file. The common module handles
 * business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val onboardingAndroidModule = module {
    single<OnboardingDatabase> {
        createOnboardingDatabase(context = androidContext())
    }
}
