package com.myfinances.ledger.di

import android.content.Context
import com.myfinances.ledger.db.AppDatabase
import com.myfinances.ledger.db.createAppDatabase
import com.myfinances.ledger.diagnostics.AndroidLogDataCorruptionReporter
import com.myfinances.ledger.diagnostics.DataCorruptionReporter
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Android-specific Koin module that provides the platform bindings [ledgerModule] resolves
 * but cannot supply: [AppDatabase], which Room can only build from an Android Context, and
 * [DataCorruptionReporter], which needs a real logging facility to send anything anywhere.
 *
 * The common module handles business-layer dependencies; this module handles the
 * infrastructure-layer singletons.
 */
val ledgerAndroidModule = module {
    single<AppDatabase> {
        createAppDatabase(context = androidContext())
    }
    single<DataCorruptionReporter> { AndroidLogDataCorruptionReporter() }
}
