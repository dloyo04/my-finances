package com.myfinances.exchange.di

import com.myfinances.exchange.db.ExchangeDatabase
import com.myfinances.exchange.db.createExchangeDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [ExchangeDatabase] using the platform context.
 *
 * This is separated from the common [com.myfinances.exchange.di.exchangeModule] because
 * Room requires an Android Context to locate the database file. The common module handles
 * business-layer dependencies; this module handles the infrastructure-layer singleton.
 */
val exchangeAndroidModule = module {
    single<ExchangeDatabase> {
        createExchangeDatabase(context = androidContext())
    }
}
