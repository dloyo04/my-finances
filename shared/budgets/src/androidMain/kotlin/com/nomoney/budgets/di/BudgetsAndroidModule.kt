package com.nomoney.budgets.di

import com.nomoney.budgets.db.BudgetsDatabase
import com.nomoney.budgets.db.createBudgetsDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [BudgetsDatabase] using the platform context.
 *
 * Separated from [com.nomoney.budgets.di.budgetsModule] because Room requires Android
 * platform types, mirroring `exchangeAndroidModule`'s split.
 */
val budgetsAndroidModule = module {
    single<BudgetsDatabase> {
        createBudgetsDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
}
