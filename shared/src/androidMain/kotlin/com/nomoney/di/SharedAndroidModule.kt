package com.nomoney.di

import com.nomoney.budgets.di.budgetsAndroidModule
import com.nomoney.categorization.di.categorizationAndroidModule
import com.nomoney.exchange.di.exchangeAndroidModule
import com.nomoney.goals.di.goalsAndroidModule
import com.nomoney.ledger.di.ledgerAndroidModule
import com.nomoney.onboarding.di.onboardingAndroidModule
import com.nomoney.recurring.di.recurringAndroidModule
import com.nomoney.security.di.securityAndroidModule
import com.nomoney.sources.di.sourcesAndroidModule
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
    securityAndroidModule,
    ledgerAndroidModule,
    categorizationAndroidModule,
    sourcesAndroidModule,
    exchangeAndroidModule,
    recurringAndroidModule,
    budgetsAndroidModule,
    goalsAndroidModule,
    onboardingAndroidModule,
)
