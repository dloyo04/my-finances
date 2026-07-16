package com.myfinances.di

import com.myfinances.budgets.di.budgetsAndroidModule
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.exchange.di.exchangeAndroidModule
import com.myfinances.goals.di.goalsAndroidModule
import com.myfinances.ledger.di.ledgerAndroidModule
import com.myfinances.onboarding.di.onboardingAndroidModule
import com.myfinances.recurring.di.recurringAndroidModule
import com.myfinances.sources.di.sourcesAndroidModule
import org.koin.core.module.Module

/**
 * The Android half of the graph: the platform bindings [sharedModules] resolves but cannot
 * provide — the Room `AppDatabase`, WorkManager-backed sync, and the connectivity monitor.
 *
 * Load it together with [sharedModules]; neither list is a complete application on its own.
 * `reportingModule` and `backupModule` have no counterpart here because they own no platform
 * bindings, which is why this list is shorter than [sharedModules].
 */
val sharedAndroidModules: List<Module> = listOf(
    ledgerAndroidModule,
    categorizationAndroidModule,
    sourcesAndroidModule,
    exchangeAndroidModule,
    recurringAndroidModule,
    budgetsAndroidModule,
    goalsAndroidModule,
    onboardingAndroidModule,
)
