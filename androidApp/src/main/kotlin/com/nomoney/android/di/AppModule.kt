package com.nomoney.android.di

import com.nomoney.android.assistant.LocalFinancialChatService
import com.nomoney.android.assistant.LocalReplyGenerator
import com.nomoney.android.mcp.McpServerConfigStore
import com.nomoney.android.mcp.McpServerController
import com.nomoney.android.mcp.McpToolDispatcher
import com.nomoney.android.planning.PlanningInsightsLoader
import com.nomoney.android.preferences.AppPreferences
import com.nomoney.feature.recurring.DetectedSubscriptionsLoader
import com.nomoney.reporting.domain.BalanceForecastLoader
import com.nomoney.reporting.domain.SubscriptionCountLoader
import com.nomoney.android.intelligence.LocalIntelligenceManager
import com.nomoney.ingestion.domain.LocalFinancialModel
import com.nomoney.android.startup.StartupViewModel
import com.nomoney.categorization.domain.CategoryTreeSeeder
import com.nomoney.android.BuildConfig
import com.nomoney.feature.accounts.di.accountsFeatureModule
import com.nomoney.feature.backup.di.backupFeatureModule
import com.nomoney.feature.budgets.di.budgetsFeatureModule
import com.nomoney.feature.categories.di.categoriesFeatureModule
import com.nomoney.feature.goals.di.goalsFeatureModule
import com.nomoney.feature.ledger.di.ledgerFeatureModule
import com.nomoney.feature.quickentry.di.quickEntryFeatureModule
import com.nomoney.feature.recurring.di.recurringFeatureModule
import com.nomoney.feature.reports.di.reportsFeatureModule
import com.nomoney.feature.settings.di.settingsFeatureModule
import com.nomoney.feature.sources.di.sourcesFeatureModule
import com.nomoney.feature.onboarding.di.onboardingFeatureModule
import com.nomoney.feature.rates.di.ratesFeatureModule
import com.nomoney.onboarding.usecase.HasCompletedSetupUseCase
import com.nomoney.onboarding.usecase.HydrateBaseCurrencyUseCase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The composition root owns startup and platform-specific adapters.
 *
 * Both use cases are adapted to plain suspending functions here rather than
 * injected as classes. That is what keeps [StartupViewModel] testable without a
 * database — see its KDoc for why the seam is shaped that way.
 */
val appModule = module {
    single { AppPreferences(androidContext()) }
    single { LocalIntelligenceManager(androidContext()) }
    single<LocalFinancialModel> { get<LocalIntelligenceManager>() }
    single {
        PlanningInsightsLoader(
            activeProfileConfig = get(),
            accountRepository = get(),
            ledgerEntryRepository = get(),
            balanceService = get(),
            recurringTemplateRepository = get(),
            budgetRepository = get(),
            savingsGoalRepository = get(),
            goalContributionRepository = get(),
        )
    }
    single<BalanceForecastLoader> { get<PlanningInsightsLoader>() }
    single<SubscriptionCountLoader> { get<PlanningInsightsLoader>() }
    single<DetectedSubscriptionsLoader> { get<PlanningInsightsLoader>() }
    single {
        val intelligence: LocalIntelligenceManager = get()
        LocalFinancialChatService(
            activeProfileConfig = get(),
            baseCurrencyConfig = get(),
            profileRepository = get(),
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            profitAndLossService = get(),
            balanceService = get(),
            recurringTemplateRepository = get(),
            budgetRepository = getOrNull(),
            savingsGoalRepository = getOrNull(),
            goalContributionRepository = getOrNull(),
            debtRepository = getOrNull(),
            balanceForecastLoader = getOrNull(),
            localReplyGenerator = LocalReplyGenerator { sys, usr -> intelligence.generateGroundedReply(sys, usr) },
        )
    }
    single { McpServerConfigStore(androidContext()) }
    single {
        McpToolDispatcher(
            activeProfileConfig = get(),
            baseCurrencyConfig = get(),
            accountRepository = get(),
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            balanceService = get(),
            profitAndLossService = get(),
            createTransaction = get(),
            recurringTemplateRepository = getOrNull(),
            budgetRepository = getOrNull(),
            savingsGoalRepository = getOrNull(),
            debtRepository = getOrNull(),
            balanceForecastLoader = getOrNull(),
        )
    }
    single { McpServerController(configStore = get(), dispatcher = get()) }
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
