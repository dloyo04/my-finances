package com.myfinances.goals.di

import com.myfinances.goals.db.GoalsDatabase
import com.myfinances.goals.db.createGoalsDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [GoalsDatabase] using the platform context.
 *
 * Separated from [com.myfinances.goals.di.goalsModule] because Room requires Android
 * platform types, mirroring `exchangeAndroidModule`'s split.
 */
val goalsAndroidModule = module {
    single<GoalsDatabase> {
        createGoalsDatabase(context = androidContext())
    }
}
