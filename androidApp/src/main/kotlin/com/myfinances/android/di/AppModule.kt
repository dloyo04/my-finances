package com.myfinances.android.di

import com.myfinances.android.preferences.AppPreferences
import com.myfinances.android.startup.StartupViewModel
import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.android.BuildConfig
import com.myfinances.feature.accounts.di.accountsFeatureModule
import com.myfinances.feature.backup.di.backupFeatureModule
import com.myfinances.feature.budgets.di.budgetsFeatureModule
import com.myfinances.feature.categories.di.categoriesFeatureModule
import com.myfinances.feature.goals.di.goalsFeatureModule
import com.myfinances.feature.ledger.di.ledgerFeatureModule
import com.myfinances.feature.quickentry.di.quickEntryFeatureModule
import com.myfinances.feature.recurring.di.recurringFeatureModule
import com.myfinances.feature.reports.di.reportsFeatureModule
import com.myfinances.feature.settings.di.settingsFeatureModule
import com.myfinances.feature.sources.di.sourcesFeatureModule
import com.myfinances.feature.onboarding.di.onboardingFeatureModule
import com.myfinances.feature.rates.di.ratesFeatureModule
import com.myfinances.onboarding.usecase.HasCompletedSetupUseCase
import com.myfinances.onboarding.usecase.HydrateBaseCurrencyUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * What the composition root itself owns: the startup gate, and nothing else.
 *
 * Both use cases are adapted to plain suspending functions here rather than
 * injected as classes. That is what keeps [StartupViewModel] testable without a
 * database — see its KDoc for why the seam is shaped that way.
 */
val appModule = module {
    single { AppPreferences(androidContext()) }
    viewModel {
        val hasCompletedSetup: HasCompletedSetupUseCase = get()
        val hydrateBaseCurrency: HydrateBaseCurrencyUseCase = get()
        val categoryTreeSeeder: CategoryTreeSeeder = get()
        StartupViewModel(
            hasCompletedSetup = { hasCompletedSetup() },
            hydrateBaseCurrency = { hydrateBaseCurrency() },
            reconcileSystemCategories = { categoryTreeSeeder.reconcileSystemCategories() },
        )
    }
}

/**
 * The UI-layer half of the graph, in the same shape `sharedModules` uses.
 *
 * Feature modules declare their own bindings; the app only decides which ones are
 * loaded. That list grows by one line per feature slice, which is the point — a
 * feature that forgot to register is a resolution failure at startup, not a
 * screen that silently never opens.
 */
val appModules: List<Module> = listOf(
    appModule,
    onboardingFeatureModule,
    ledgerFeatureModule,
    categoriesFeatureModule(),
    sourcesFeatureModule(),
    ratesFeatureModule,
    accountsFeatureModule,
    quickEntryFeatureModule,
    backupFeatureModule,
    budgetsFeatureModule,
    reportsFeatureModule,
    recurringFeatureModule,
    goalsFeatureModule,
    // The version string comes from the composition root's own BuildConfig
    // because `:feature:settings` also builds for iOS, where it does not exist.
    settingsFeatureModule(appVersion = BuildConfig.VERSION_NAME),
)
