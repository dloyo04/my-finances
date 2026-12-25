package com.nomoney.exchange.di

import com.nomoney.exchange.db.ExchangeDatabase
import com.nomoney.exchange.db.createExchangeDatabase
import com.nomoney.exchange.sync.AndroidNetworkMonitor
import com.nomoney.exchange.sync.BackgroundWorkPort
import com.nomoney.exchange.sync.ConnectivityRestoredSyncTrigger
import com.nomoney.exchange.sync.ExchangeRateNetworkPort
import com.nomoney.exchange.sync.KtorExchangeRateNetworkAdapter
import com.nomoney.exchange.sync.NetworkMonitor
import com.nomoney.exchange.sync.WorkManagerBackgroundWorkPort
import com.nomoney.exchange.sync.createExchangeHttpClient
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [ExchangeDatabase] and the
 * exchange-rate sync infrastructure using the platform context.
 *
 * This is separated from the common [com.nomoney.exchange.di.exchangeModule] because
 * Room, WorkManager, `ConnectivityManager`, and Ktor's OkHttp engine all require Android
 * platform types. The common module handles business-layer dependencies; this module
 * handles the infrastructure-layer singletons.
 */
val exchangeAndroidModule = module {
    single<ExchangeDatabase> {
        createExchangeDatabase(context = androidContext(), openHelperFactory = getOrNull())
    }
    single<NetworkMonitor> { AndroidNetworkMonitor(androidContext()) }
    single<HttpClient> { createExchangeHttpClient() }
    single<ExchangeRateNetworkPort> { KtorExchangeRateNetworkAdapter(get()) }
    single<BackgroundWorkPort> { WorkManagerBackgroundWorkPort(androidContext()) }
    single {
        ConnectivityRestoredSyncTrigger(
            context = androidContext(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            syncManager = get(),
        )
    }
}
