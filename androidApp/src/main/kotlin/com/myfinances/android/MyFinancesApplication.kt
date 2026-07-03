package com.myfinances.android

import android.app.Application
import com.myfinances.categorization.di.categorizationAndroidModule
import com.myfinances.categorization.di.categorizationModule
import com.myfinances.exchange.di.exchangeAndroidModule
import com.myfinances.exchange.di.exchangeModule
import com.myfinances.ledger.di.ledgerAndroidModule
import com.myfinances.ledger.di.ledgerModule
import com.myfinances.recurring.di.recurringAndroidModule
import com.myfinances.recurring.di.recurringModule
import com.myfinances.sources.di.sourcesAndroidModule
import com.myfinances.sources.di.sourcesModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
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
            )
        }
    }
}
