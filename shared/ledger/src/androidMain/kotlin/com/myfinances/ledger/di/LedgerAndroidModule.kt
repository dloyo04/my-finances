package com.myfinances.ledger.di

import android.content.Context
import com.myfinances.ledger.db.AppDatabase
import com.myfinances.ledger.db.createAppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides [AppDatabase] using the platform context.
 *
 * This is separated from the common [ledgerModule] because Room requires an Android
 * Context to locate the database file. The common module handles business-layer
 * dependencies; this module handles the infrastructure-layer singleton.
 */
val ledgerAndroidModule = module {
    single<AppDatabase> {
        createAppDatabase(context = androidContext())
    }
}
