package com.nomoney.di

import com.nomoney.backup.di.backupModule
import com.nomoney.budgets.di.budgetsModule
import com.nomoney.categorization.di.categorizationModule
import com.nomoney.exchange.di.exchangeModule
import com.nomoney.goals.di.goalsModule
import com.nomoney.ledger.di.ledgerModule
import com.nomoney.onboarding.di.onboardingModule
import com.nomoney.recurring.di.recurringModule
import com.nomoney.reporting.di.reportingModule
import com.nomoney.sources.di.sourcesModule
import org.koin.core.module.Module

/**
 * Every capability's common-code Koin module, in one list.
 *
 * This is only half of the graph: these modules resolve platform-provided bindings — the
 * `AppDatabase` above all — that only a platform module can supply. Loading this list alone
 * yields an application that resolves pure services and fails on anything database-backed.
 * Each platform pairs it with its own list (`sharedAndroidModules` in androidMain) and loads
 * both, which is what `NoMoneyApplication` does.
 *
 * `:shared:security` is absent because it has no code yet — see shared/security/README.md.
 */
val sharedModules: List<Module> = listOf(
    ledgerModule,
    categorizationModule,
    sourcesModule,
    exchangeModule,
    recurringModule,
    reportingModule,
    budgetsModule,
    goalsModule,
    onboardingModule,
    backupModule,
)
