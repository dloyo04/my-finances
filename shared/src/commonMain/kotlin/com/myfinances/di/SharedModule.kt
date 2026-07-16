package com.myfinances.di

import com.myfinances.backup.di.backupModule
import com.myfinances.budgets.di.budgetsModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.exchange.di.exchangeModule
import com.myfinances.goals.di.goalsModule
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.onboarding.di.onboardingModule
import com.myfinances.recurring.di.recurringModule
import com.myfinances.reporting.di.reportingModule
import com.myfinances.sources.di.sourcesModule
import org.koin.core.module.Module

/**
 * Every capability's common-code Koin module, in one list.
 *
 * This is only half of the graph: these modules resolve platform-provided bindings — the
 * `AppDatabase` above all — that only a platform module can supply. Loading this list alone
 * yields an application that resolves pure services and fails on anything database-backed.
 * Each platform pairs it with its own list (`sharedAndroidModules` in androidMain) and loads
 * both, which is what `MyFinancesApplication` does.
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
