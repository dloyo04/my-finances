package com.myfinances.android

import android.app.Application
import com.myfinances.backup.di.backupModule
import com.myfinances.budgets.di.budgetsAndroidModule
import com.myfinances.budgets.di.budgetsModule
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.exchange.di.exchangeAndroidModule
import com.myfinances.exchange.di.exchangeModule
import com.myfinances.exchange.sync.ConnectivityRestoredSyncTrigger
import com.myfinances.exchange.usecase.ScheduleExchangeRateSyncUseCase
import com.myfinances.goals.di.goalsAndroidModule
import com.myfinances.goals.di.goalsModule
import com.myfinances.ledger.di.ledgerAndroidModule
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.onboarding.di.onboardingAndroidModule
import com.myfinances.onboarding.di.onboardingModule
import com.myfinances.recurring.di.recurringAndroidModule
import com.myfinances.recurring.di.recurringModule
import com.myfinances.reporting.di.reportingModule
import com.myfinances.sources.di.sourcesAndroidModule
import com.myfinances.sources.di.sourcesModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/**
 * Application entry point. Initializes Koin for dependency injection.
 *
 * Wires each capability module (DI + platform bindings) as it is implemented.
 */
class MyFinancesApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@MyFinancesApplication)
            modules(
                ledgerAndroidModule,
                ledgerModule,
                categorizationAndroidModule,
                categorizationModule,
                sourcesAndroidModule,
                sourcesModule,
                exchangeAndroidModule,
                exchangeModule,
                recurringAndroidModule,
                recurringModule,
                reportingModule,
                budgetsAndroidModule,
                budgetsModule,
                goalsAndroidModule,
                goalsModule,
                onboardingAndroidModule,
                onboardingModule,
                backupModule,
            )
        }

        // Schedule the periodic exchange-rate sync and start the connectivity-restored
        // trigger — best-effort background sync, never blocks app startup.
        val koin = GlobalContext.get()
        koin.get<ScheduleExchangeRateSyncUseCase>().invoke()
        koin.get<ConnectivityRestoredSyncTrigger>().start()
    }
}
