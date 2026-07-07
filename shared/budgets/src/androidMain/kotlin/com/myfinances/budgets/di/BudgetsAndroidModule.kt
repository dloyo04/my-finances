package com.myfinances.budgets.di

import com.myfinances.budgets.db.BudgetsDatabase
import com.myfinances.budgets.db.createBudgetsDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [BudgetsDatabase] using the platform context.
 *
 * Separated from [com.myfinances.budgets.di.budgetsModule] because Room requires Android
 * platform types, mirroring `exchangeAndroidModule`'s split.
 */
val budgetsAndroidModule = module {
    single<BudgetsDatabase> {
        createBudgetsDatabase(context = androidContext())
    }
}
